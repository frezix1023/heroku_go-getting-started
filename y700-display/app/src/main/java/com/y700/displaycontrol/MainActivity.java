package com.y700.displaycontrol;

import android.app.Activity;
import android.os.Bundle;
import android.graphics.Typeface;
import android.view.View;
import android.widget.*;
import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class MainActivity extends Activity {
    private final ExecutorService worker = Executors.newSingleThreadExecutor();
    private TextView status;
    private TextView output;
    private EditText width;
    private EditText height;
    private EditText density;

    private int dp(float value) {
        return (int) (value * getResources().getDisplayMetrics().density + 0.5f);
    }

    @Override
    public void onCreate(Bundle state) {
        super.onCreate(state);

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(dp(18), dp(18), dp(18), dp(18));
        root.setBackgroundColor(0xFFF5F6F8);

        TextView title = new TextView(this);
        title.setText("Y700 显示参数控制");
        title.setTextSize(23);
        title.setTypeface(null, Typeface.BOLD);
        title.setTextColor(0xFF172033);
        root.addView(title);

        TextView note = new TextView(this);
        note.setText("分开设置分辨率与屏幕密度。两个重置按钮分别恢复系统默认值，不会把 440 DPI 或其他数值写死。首次使用需要在 KernelSU 中允许本应用获取 Root 权限。");
        note.setTextSize(14);
        note.setTextColor(0xFF596579);
        note.setPadding(0, dp(8), 0, dp(12));
        root.addView(note);

        status = new TextView(this);
        status.setText("正在读取当前显示参数…");
        status.setTextSize(14);
        status.setTextColor(0xFF172033);
        status.setPadding(dp(12), dp(12), dp(12), dp(12));
        status.setBackgroundColor(0xFFFFFFFF);
        root.addView(status);

        root.addView(section("分辨率"));
        LinearLayout dimensions = new LinearLayout(this);
        dimensions.setOrientation(LinearLayout.HORIZONTAL);

        width = field("宽度");
        height = field("高度");
        width.setText("1904");
        height.setText("3040");

        dimensions.addView(width, new LinearLayout.LayoutParams(0, dp(50), 1));
        Space gap = new Space(this);
        dimensions.addView(gap, new LinearLayout.LayoutParams(dp(10), 1));
        dimensions.addView(height, new LinearLayout.LayoutParams(0, dp(50), 1));
        root.addView(dimensions);

        root.addView(button("应用分辨率", 0xFF2457C5, v -> applySize()));
        root.addView(button("重置分辨率", 0xFF667085, v -> runCommand("wm size reset")));

        root.addView(section("屏幕密度（DPI）"));
        density = field("例如 516");
        density.setText("516");
        root.addView(density);

        root.addView(button("应用密度", 0xFF2457C5, v -> applyDensity()));
        root.addView(button("重置密度", 0xFF667085, v -> runCommand("wm density reset")));
        root.addView(button("刷新当前状态", 0xFF344054, v -> refreshStatus()));

        output = new TextView(this);
        output.setTextSize(12);
        output.setTextColor(0xFF344054);
        output.setPadding(0, dp(12), 0, dp(12));
        root.addView(output);

        ScrollView scroll = new ScrollView(this);
        scroll.addView(root);
        setContentView(scroll);

        refreshStatus();
    }

    private TextView section(String text) {
        TextView view = new TextView(this);
        view.setText(text);
        view.setTextSize(17);
        view.setTypeface(null, Typeface.BOLD);
        view.setTextColor(0xFF172033);
        view.setPadding(0, dp(18), 0, dp(8));
        return view;
    }

    private EditText field(String hint) {
        EditText edit = new EditText(this);
        edit.setSingleLine(true);
        edit.setTextSize(16);
        edit.setHint(hint);
        edit.setInputType(2);
        edit.setPadding(dp(10), 0, dp(10), 0);
        edit.setBackgroundColor(0xFFFFFFFF);
        return edit;
    }

    private Button button(String text, int color, View.OnClickListener listener) {
        Button button = new Button(this);
        button.setText(text);
        button.setTextColor(0xFFFFFFFF);
        button.setAllCaps(false);
        button.setBackgroundTintList(
                android.content.res.ColorStateList.valueOf(color));
        LinearLayout.LayoutParams params =
                new LinearLayout.LayoutParams(-1, dp(48));
        params.topMargin = dp(7);
        button.setLayoutParams(params);
        button.setOnClickListener(listener);
        return button;
    }

    private void applySize() {
        try {
            int w = Integer.parseInt(width.getText().toString().trim());
            int h = Integer.parseInt(height.getText().toString().trim());
            if (w < 320 || h < 320 || w > 10000 || h > 10000) {
                throw new IllegalArgumentException();
            }
            runCommand("wm size " + w + "x" + h);
        } catch (Exception e) {
            show("分辨率输入无效，请填写合理的宽度和高度。");
        }
    }

    private void applyDensity() {
        try {
            int value = Integer.parseInt(density.getText().toString().trim());
            if (value < 80 || value > 1000) {
                throw new IllegalArgumentException();
            }
            runCommand("wm density " + value);
        } catch (Exception e) {
            show("密度输入无效，请填写 80–1000 之间的 DPI。");
        }
    }

    private void runCommand(String command) {
        show("正在执行：" + command);
        worker.execute(() -> {
            Result result = execRoot(command);
            runOnUiThread(() -> {
                show((result.ok ? "执行成功：" : "执行失败：") + command
                        + (result.text.isEmpty() ? "" : "\n" + result.text));
                refreshStatus();
            });
        });
    }

    private void refreshStatus() {
        worker.execute(() -> {
            Result result = execRoot("wm size; echo __DENSITY__; wm density");
            runOnUiThread(() -> {
                if (result.ok) {
                    status.setText("当前状态\n" + result.text);
                } else {
                    status.setText("读取失败：请在 KernelSU 中允许本应用获取 Root 权限。\n"
                            + result.text);
                }
            });
        });
    }

    private void show(String text) {
        output.setText(text);
    }

    private static class Result {
        boolean ok;
        String text = "";
    }

    private Result execRoot(String command) {
        Result result = new Result();
        StringBuilder output = new StringBuilder();

        try {
            Process process = new ProcessBuilder("su", "-c", command)
                    .redirectErrorStream(true)
                    .start();

            try (BufferedReader reader = new BufferedReader(
                    new InputStreamReader(process.getInputStream()))) {
                String line;
                while ((line = reader.readLine()) != null) {
                    output.append(line).append('\n');
                }
            }

            int exitCode = process.waitFor();
            result.ok = exitCode == 0;
            result.text = output.toString().trim();
        } catch (Exception e) {
            result.ok = false;
            result.text = e.toString();
        }
        return result;
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        worker.shutdown();
    }
}
