package com.enisoft.rrclone;

import android.app.Activity;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;

public class MainActivity extends Activity {
    private GameView gameView;
    private LinearLayout menu;

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        gameView = new GameView(this);
        setContentView(gameView);
        gameView.setState(new GameState());
        gameView.getState().reset();

        menu = new LinearLayout(this);
        menu.setOrientation(LinearLayout.VERTICAL);
        menu.setPadding(40, 40, 40, 40);

        Button easy = new Button(this);
        easy.setText("Easy");
        easy.setOnClickListener(v -> start(0));

        Button med = new Button(this);
        med.setText("Medium");
        med.setOnClickListener(v -> start(1));

        Button hard = new Button(this);
        hard.setText("Hard");
        hard.setOnClickListener(v -> start(2));

        menu.addView(easy);
        menu.addView(med);
        menu.addView(hard);

        // overlay menu inside game view
        gameView.setMenu(menu);
    }

    private void start(int diff) {
        GameState s = gameView.getState();
        s.difficulty = diff;
        s.reset();
        gameView.hideMenu();
        gameView.invalidate();
    }

    @Override protected void onResume() {
        super.onResume();
        if (gameView != null) gameView.resume();
    }

    @Override protected void onPause() {
        super.onPause();
        if (gameView != null) gameView.pause();
    }
}
