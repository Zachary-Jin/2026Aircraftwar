package edu.hitsz.server.battle;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.io.PrintWriter;
import java.net.ServerSocket;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * 双人对战 TCP 服务端（课件实验五第 5、10、15 页）：
 * ① 配对开局：凑齐 2 人广播 START；
 * ② 消息转发：把一方的分数实时转给对方；
 * ③ 结算裁决：双方阵亡后比较分数，下发唯一结果。
 * 交换格式为一行一条 JSON，用 println / readLine 分帧。
 */
public final class BattleServer {

    private static BattleServer instance;

    private final ServerSocket server;
    private final Object lock = new Object();
    private final List<Client> waiting = new ArrayList<>();
    private final List<Room> rooms = new ArrayList<>();
    private volatile boolean running = true;

    private BattleServer(int port) throws IOException {
        this.server = new ServerSocket(port);
    }

    /** Windows 登录时可以单独启动对战服务，不依赖云榜和数据库。 */
    public static void main(String[] args) throws IOException {
        new BattleServer(8888).acceptClients();
    }

    /** 启动监听；端口传 0 时由系统分配，测试用。 */
    public static synchronized void start(int port) {
        if (instance != null) {
            return;
        }
        try {
            instance = new BattleServer(port);
            instance.listen();
            System.out.println("[battle] 对战服务已启动，端口 " + instance.server.getLocalPort());
        } catch (IOException failure) {
            System.out.println("[battle] 对战服务启动失败：" + failure.getMessage());
        }
    }

    public static synchronized void stop() {
        if (instance == null) {
            return;
        }
        instance.running = false;
        try {
            instance.server.close();
        } catch (IOException ignored) {
            // 关闭监听即可，已建立的连接由各自的收尾逻辑关闭。
        }
        instance = null;
    }

    public static synchronized int port() {
        return instance == null ? -1 : instance.server.getLocalPort();
    }

    private void listen() {
        Thread thread = new Thread(this::acceptClients, "battle-accept");
        thread.setDaemon(true);
        thread.start();
    }

    private void acceptClients() {
        while (running) {
            try {
                Socket socket = server.accept();
                Client client = new Client(socket);
                client.start();
            } catch (IOException failure) {
                if (running) {
                    System.out.println("[battle] 接受连接失败：" + failure.getMessage());
                }
            }
        }
    }

    /** 进等待队列；凑满两人就开一局。 */
    private void join(Client client) {
        synchronized (lock) {
            if (client.room() != null) {
                return;
            }
            waiting.add(client);
            if (waiting.size() < 2) {
                client.send(BattleProtocol.waiting());
                return;
            }
            Client first = waiting.remove(0);
            Client second = waiting.remove(0);
            Room room = new Room(first, second);
            rooms.add(room);
            room.begin();
        }
    }

    private void leave(Client client) {
        Room toAbandon = null;
        synchronized (lock) {
            waiting.remove(client);
            for (Room room : new ArrayList<>(rooms)) {
                if (room.contains(client)) {
                    rooms.remove(room);
                    toAbandon = room;
                }
            }
        }
        // 先释放 lock 再进 abandon，避免与 dead()→settle()→roomFinished() 的锁顺序反转（Room→lock）形成死锁。
        if (toAbandon != null) {
            toAbandon.abandon(client);
        }
    }

    private void roomFinished(Room room) {
        synchronized (lock) {
            rooms.remove(room);
        }
    }

    /** 一个玩家的连接：独立读线程 + 同步写方法。 */
    private final class Client {

        private final Socket socket;
        private final BufferedReader in;
        private final PrintWriter out;
        private volatile Room room;

        Client(Socket socket) throws IOException {
            this.socket = socket;
            this.in = new BufferedReader(new InputStreamReader(socket.getInputStream(), StandardCharsets.UTF_8));
            this.out = new PrintWriter(
                    new OutputStreamWriter(socket.getOutputStream(), StandardCharsets.UTF_8), true);
        }

        void start() {
            Thread thread = new Thread(this::read, "battle-client");
            thread.setDaemon(true);
            thread.start();
        }

        private void read() {
            try {
                String line;
                while ((line = in.readLine()) != null) {
                    Map<String, Object> message = BattleProtocol.parse(line);
                    String type = String.valueOf(message.get("type"));
                    Room current = room;
                    if ("JOIN".equals(type)) {
                        join(this);
                    } else if (current != null) {
                        int score = BattleProtocol.number(message, "score");
                        if ("SCORE".equals(type)) {
                            current.score(this, score);
                        } else if ("DEAD".equals(type)) {
                            current.dead(this, score);
                        }
                    }
                }
            } catch (Exception failure) {
                System.out.println("[battle] 玩家连接中断：" + failure.getMessage());
            } finally {
                close();
                leave(this);
            }
        }

        synchronized void send(String json) {
            out.println(json);
        }

        void close() {
            try {
                socket.close();
            } catch (IOException ignored) {
                // 已经关闭。
            }
        }

        Room room() {
            return room;
        }

        void room(Room room) {
            this.room = room;
        }
    }

    /** 一局对战：两名玩家、各自分数与阵亡状态。 */
    private final class Room {

        private final Client first;
        private final Client second;
        private final String matchId = UUID.randomUUID().toString().substring(0, 8);
        private int firstScore;
        private int secondScore;
        private boolean firstDead;
        private boolean secondDead;
        private boolean finished;

        Room(Client first, Client second) {
            this.first = first;
            this.second = second;
            first.room(this);
            second.room(this);
        }

        void begin() {
            first.send(BattleProtocol.start(1, matchId));
            second.send(BattleProtocol.start(2, matchId));
            broadcastState();
        }

        synchronized void score(Client client, int score) {
            if (finished) {
                return;
            }
            setScore(client, score);
            broadcastState();
        }

        synchronized void dead(Client client, int score) {
            if (finished) {
                return;
            }
            setScore(client, score);
            if (client == first) {
                firstDead = true;
            } else {
                secondDead = true;
            }
            broadcastState();
            if (firstDead && secondDead) {
                settle();
            }
        }

        synchronized void abandon(Client leaver) {
            if (finished) {
                return;
            }
            Client rival = other(leaver);
            finished = true;
            rival.send(BattleProtocol.result("LEFT", scoreOf(rival), scoreOf(leaver)));
            closeAll();
        }

        boolean contains(Client client) {
            return client == first || client == second;
        }

        private void settle() {
            finished = true;
            first.send(BattleProtocol.result(outcome(firstScore, secondScore), firstScore, secondScore));
            second.send(BattleProtocol.result(outcome(secondScore, firstScore), secondScore, firstScore));
            closeAll();
            BattleServer.this.roomFinished(this);
        }

        private void broadcastState() {
            first.send(BattleProtocol.state(firstScore, secondScore, firstDead, secondDead));
            second.send(BattleProtocol.state(secondScore, firstScore, secondDead, firstDead));
        }

        private void setScore(Client client, int score) {
            if (client == first) {
                firstScore = score;
            } else {
                secondScore = score;
            }
        }

        private int scoreOf(Client client) {
            return client == first ? firstScore : secondScore;
        }

        private Client other(Client client) {
            return client == first ? second : first;
        }

        private String outcome(int self, int rival) {
            if (self > rival) {
                return "WIN";
            }
            return self < rival ? "LOSE" : "DRAW";
        }

        private void closeAll() {
            first.close();
            second.close();
        }
    }
}
