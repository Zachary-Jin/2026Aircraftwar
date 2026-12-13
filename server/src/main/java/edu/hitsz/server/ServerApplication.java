package edu.hitsz.server;

import java.util.Map;

import edu.hitsz.server.battle.BattleServer;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Bean;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@SpringBootApplication
public class ServerApplication {

    public static void main(String[] args) {
        SpringApplication.run(ServerApplication.class, args);
    }

    /** 云榜之外再起一个 TCP 对战服务；与服务同进程，课堂演示只需启动一次。 */
    @Bean
    CommandLineRunner battleServer(@Value("${battle.port:8888}") int port,
                                   @Value("${battle.enabled:true}") boolean enabled) {
        return args -> {
            if (enabled) {
                BattleServer.start(port);
            }
        };
    }

    @GetMapping("/health")
    public Map<String, String> health() {
        return Map.of("status", "up", "battle", "tcp");
    }
}
