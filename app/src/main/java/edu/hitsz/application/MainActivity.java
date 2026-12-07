package edu.hitsz.application;

import android.app.Activity;
import android.os.Bundle;
import android.widget.ImageView;
import edu.hitsz.aircraftwar.R;

public class MainActivity extends Activity {
    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        setContentView(R.layout.activity_main);
        ImageManager images = new ImageManager(getResources());
        ((ImageView) findViewById(R.id.map)).setImageBitmap(images.get(R.drawable.bg));
        ((ImageView) findViewById(R.id.hero)).setImageBitmap(images.get(R.drawable.hero));
    }
}
