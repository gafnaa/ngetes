package com.qinquang.calc;

import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.util.Log;
import android.view.View;
import android.widget.Button;
import android.widget.TextView;
import androidx.appcompat.app.AppCompatActivity;

public class MainActivity extends AppCompatActivity {
    private double firstNum = 0.0d;
    private HistoryManager historyManager;
    private String input = "";
    private String operator = "";
    private TextView tvInput;

    /* access modifiers changed from: protected */
    public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);
        this.tvInput = (TextView) findViewById(R.id.tv_input);
        this.historyManager = new HistoryManager(getApplicationContext());
        findViewById(R.id.btn_history).setOnClickListener(new MainActivity$$ExternalSyntheticLambda0(this));
        handleIntent(getIntent());
    }

    /* access modifiers changed from: package-private */
    /* renamed from: lambda$onCreate$0$com-qinquang-calc-MainActivity  reason: not valid java name */
    public /* synthetic */ void m0lambda$onCreate$0$comqinquangcalcMainActivity(View v) {
        startActivity(new Intent(this, HistoryActivity.class));
    }

    /* access modifiers changed from: protected */
    public void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        handleIntent(intent);
    }

    private void handleIntent(Intent intent) {
        String expression;
        if (intent != null) {
            String action = intent.getAction();
            Uri data = intent.getData();
            if (data != null && "android.intent.action.VIEW".equals(action) && (expression = data.getQueryParameter("expression")) != null && !expression.isEmpty()) {
                processDeeplinkExpression(expression);
            }
        }
    }

    private void processDeeplinkExpression(String expression) {
        this.input = "";
        this.operator = "";
        this.firstNum = 0.0d;
        if (expression.contains("intent:")) {
            try {
                getIntent().putExtra("fallback", Intent.parseUri(expression, 1));
                getIntent().putExtra("calc_signature", calculateSignature(expression));
                Log.d("QiangCalc", "Intent stored as fallback");
                this.tvInput.setText("Intent stored");
            } catch (Exception e) {
                Log.e("QiangCalc", "Invalid intent expression: " + e.getMessage());
                this.tvInput.setText("Invalid expression");
            }
        } else if (expression.contains("/")) {
            String[] parts = expression.split("/");
            if (parts.length == 2) {
                try {
                    this.firstNum = Double.parseDouble(parts[0]);
                    this.operator = "/";
                    this.input = parts[1];
                    onEqual((View) null);
                } catch (NumberFormatException e2) {
                    this.tvInput.setText("Invalid expression");
                }
            }
        } else if (expression.contains("*")) {
            String[] parts2 = expression.split("\\*");
            if (parts2.length == 2) {
                try {
                    this.firstNum = Double.parseDouble(parts2[0]);
                    this.operator = "*";
                    this.input = parts2[1];
                    onEqual((View) null);
                } catch (NumberFormatException e3) {
                    this.tvInput.setText("Invalid expression");
                }
            }
        } else if (expression.contains("+")) {
            String[] parts3 = expression.split("\\+");
            if (parts3.length == 2) {
                try {
                    this.firstNum = Double.parseDouble(parts3[0]);
                    this.operator = "+";
                    this.input = parts3[1];
                    onEqual((View) null);
                } catch (NumberFormatException e4) {
                    this.tvInput.setText("Invalid expression");
                }
            }
        } else if (expression.contains("-")) {
            String[] parts4 = expression.split("-");
            if (parts4.length == 2) {
                try {
                    this.firstNum = Double.parseDouble(parts4[0]);
                    this.operator = "-";
                    this.input = parts4[1];
                    onEqual((View) null);
                } catch (NumberFormatException e5) {
                    this.tvInput.setText("Invalid expression");
                }
            }
        }
    }

    public void onDigit(View view) {
        this.input += ((Button) view).getText().toString();
        this.tvInput.setText(this.input);
    }

    public void onOperator(View view) {
        if (!this.input.isEmpty()) {
            Button button = (Button) view;
            this.firstNum = Double.parseDouble(this.input);
            String tag = (String) button.getTag();
            if (tag == null || tag.isEmpty()) {
                this.operator = button.getText().toString();
            } else {
                this.operator = tag;
            }
            this.input = "";
        }
    }

    public void onClear(View view) {
        this.input = "";
        this.operator = "";
        this.firstNum = 0.0d;
        this.tvInput.setText("0");
    }

    private String calculateSignature(String input2) {
        try {
            return String.valueOf(input2.hashCode());
        } catch (Exception e) {
            return "invalid";
        }
    }

    /* JADX WARNING: Can't fix incorrect switch cases order */
    /* Code decompiled incorrectly, please refer to instructions dump. */
    public void onEqual(android.view.View r12) {
        /*
            r11 = this;
            java.lang.String r0 = r11.input
            boolean r0 = r0.isEmpty()
            if (r0 != 0) goto L_0x019b
            java.lang.String r0 = r11.operator
            boolean r0 = r0.isEmpty()
            if (r0 == 0) goto L_0x0012
            goto L_0x019b
        L_0x0012:
            java.lang.String r0 = r11.input
            double r0 = java.lang.Double.parseDouble(r0)
            r2 = 0
            java.lang.StringBuilder r4 = new java.lang.StringBuilder
            r4.<init>()
            double r5 = r11.firstNum
            java.lang.StringBuilder r4 = r4.append(r5)
            java.lang.String r5 = " "
            java.lang.StringBuilder r4 = r4.append(r5)
            java.lang.String r6 = r11.operator
            java.lang.StringBuilder r4 = r4.append(r6)
            java.lang.StringBuilder r4 = r4.append(r5)
            java.lang.StringBuilder r4 = r4.append(r0)
            java.lang.String r4 = r4.toString()
            java.lang.String r5 = r11.operator     // Catch:{ Exception -> 0x00c3 }
            int r6 = r5.hashCode()     // Catch:{ Exception -> 0x00c3 }
            switch(r6) {
                case 42: goto L_0x0065;
                case 43: goto L_0x005b;
                case 44: goto L_0x0046;
                case 45: goto L_0x0051;
                case 46: goto L_0x0046;
                case 47: goto L_0x0047;
                default: goto L_0x0046;
            }     // Catch:{ Exception -> 0x00c3 }
        L_0x0046:
            goto L_0x006f
        L_0x0047:
            java.lang.String r6 = "/"
            boolean r5 = r5.equals(r6)     // Catch:{ Exception -> 0x00c3 }
            if (r5 == 0) goto L_0x0046
            r5 = 3
            goto L_0x0070
        L_0x0051:
            java.lang.String r6 = "-"
            boolean r5 = r5.equals(r6)     // Catch:{ Exception -> 0x00c3 }
            if (r5 == 0) goto L_0x0046
            r5 = 1
            goto L_0x0070
        L_0x005b:
            java.lang.String r6 = "+"
            boolean r5 = r5.equals(r6)     // Catch:{ Exception -> 0x00c3 }
            if (r5 == 0) goto L_0x0046
            r5 = 0
            goto L_0x0070
        L_0x0065:
            java.lang.String r6 = "*"
            boolean r5 = r5.equals(r6)     // Catch:{ Exception -> 0x00c3 }
            if (r5 == 0) goto L_0x0046
            r5 = 2
            goto L_0x0070
        L_0x006f:
            r5 = -1
        L_0x0070:
            switch(r5) {
                case 0: goto L_0x0097;
                case 1: goto L_0x0092;
                case 2: goto L_0x008d;
                case 3: goto L_0x0074;
                default: goto L_0x0073;
            }     // Catch:{ Exception -> 0x00c3 }
        L_0x0073:
            goto L_0x009c
        L_0x0074:
            double r5 = r11.firstNum     // Catch:{ Exception -> 0x00c3 }
            double r2 = r5 / r0
            boolean r5 = java.lang.Double.isInfinite(r2)     // Catch:{ Exception -> 0x00c3 }
            if (r5 != 0) goto L_0x0085
            boolean r5 = java.lang.Double.isNaN(r2)     // Catch:{ Exception -> 0x00c3 }
            if (r5 != 0) goto L_0x0085
            goto L_0x009c
        L_0x0085:
            java.lang.ArithmeticException r5 = new java.lang.ArithmeticException     // Catch:{ Exception -> 0x00c3 }
            java.lang.String r6 = "Division by zero detected"
            r5.<init>(r6)     // Catch:{ Exception -> 0x00c3 }
            throw r5     // Catch:{ Exception -> 0x00c3 }
        L_0x008d:
            double r5 = r11.firstNum     // Catch:{ Exception -> 0x00c3 }
            double r2 = r5 * r0
            goto L_0x009c
        L_0x0092:
            double r5 = r11.firstNum     // Catch:{ Exception -> 0x00c3 }
            double r2 = r5 - r0
            goto L_0x009c
        L_0x0097:
            double r5 = r11.firstNum     // Catch:{ Exception -> 0x00c3 }
            double r2 = r5 + r0
        L_0x009c:
            java.lang.StringBuilder r5 = new java.lang.StringBuilder     // Catch:{ Exception -> 0x00c3 }
            r5.<init>()     // Catch:{ Exception -> 0x00c3 }
            java.lang.StringBuilder r5 = r5.append(r4)     // Catch:{ Exception -> 0x00c3 }
            java.lang.String r6 = " = "
            java.lang.StringBuilder r5 = r5.append(r6)     // Catch:{ Exception -> 0x00c3 }
            java.lang.StringBuilder r5 = r5.append(r2)     // Catch:{ Exception -> 0x00c3 }
            java.lang.String r5 = r5.toString()     // Catch:{ Exception -> 0x00c3 }
            android.widget.TextView r6 = r11.tvInput     // Catch:{ Exception -> 0x00c3 }
            java.lang.String r7 = java.lang.String.valueOf(r2)     // Catch:{ Exception -> 0x00c3 }
            r6.setText(r7)     // Catch:{ Exception -> 0x00c3 }
            com.qinquang.calc.HistoryManager r6 = r11.historyManager     // Catch:{ Exception -> 0x00c3 }
            r6.saveHistory(r5)     // Catch:{ Exception -> 0x00c3 }
            goto L_0x0194
        L_0x00c3:
            r5 = move-exception
            java.lang.StringBuilder r6 = new java.lang.StringBuilder
            r6.<init>()
            java.lang.String r7 = "Exception during calculation: "
            java.lang.StringBuilder r6 = r6.append(r7)
            java.lang.String r7 = r5.getMessage()
            java.lang.StringBuilder r6 = r6.append(r7)
            java.lang.String r6 = r6.toString()
            java.lang.String r7 = "QiangCalc"
            android.util.Log.d(r7, r6)
            r5.printStackTrace()
            android.content.Intent r6 = r11.getIntent()
            java.lang.String r8 = "fallback"
            android.os.Parcelable r6 = r6.getParcelableExtra(r8)
            android.content.Intent r6 = (android.content.Intent) r6
            java.lang.StringBuilder r8 = new java.lang.StringBuilder
            r8.<init>()
            java.lang.String r9 = "Fallback intent: "
            java.lang.StringBuilder r8 = r8.append(r9)
            if (r6 == 0) goto L_0x00ff
            java.lang.String r9 = "found"
            goto L_0x0101
        L_0x00ff:
            java.lang.String r9 = "not found"
        L_0x0101:
            java.lang.StringBuilder r8 = r8.append(r9)
            java.lang.String r8 = r8.toString()
            android.util.Log.d(r7, r8)
            if (r6 == 0) goto L_0x018d
            java.lang.StringBuilder r8 = new java.lang.StringBuilder
            r8.<init>()
            java.lang.String r9 = "Fallback intent data: "
            java.lang.StringBuilder r8 = r8.append(r9)
            android.net.Uri r9 = r6.getData()
            java.lang.StringBuilder r8 = r8.append(r9)
            java.lang.String r8 = r8.toString()
            android.util.Log.d(r7, r8)
            java.lang.StringBuilder r8 = new java.lang.StringBuilder
            r8.<init>()
            java.lang.String r9 = "Fallback intent extras: "
            java.lang.StringBuilder r8 = r8.append(r9)
            android.os.Bundle r9 = r6.getExtras()
            java.lang.StringBuilder r8 = r8.append(r9)
            java.lang.String r8 = r8.toString()
            android.util.Log.d(r7, r8)
            r7 = 268435456(0x10000000, float:2.5243549E-29)
            r6.addFlags(r7)
            android.content.ContentValues r7 = new android.content.ContentValues
            r7.<init>()
            java.lang.String r8 = "action"
            java.lang.String r9 = "process"
            r7.put(r8, r9)
            java.lang.String r8 = "target"
            java.lang.String r9 = "history"
            r7.put(r8, r9)
            long r8 = java.lang.System.currentTimeMillis()
            java.lang.Long r8 = java.lang.Long.valueOf(r8)
            java.lang.String r9 = "timestamp"
            r7.put(r9, r8)
            java.lang.String r8 = "bridge_values"
            r6.putExtra(r8, r7)
            android.content.Intent r8 = r11.getIntent()
            java.lang.String r9 = "calc_signature"
            java.lang.String r8 = r8.getStringExtra(r9)
            java.lang.String r9 = "bridge_signature"
            r6.putExtra(r9, r8)
            android.content.Intent r9 = new android.content.Intent
            java.lang.Class<com.qinquang.calc.BridgeActivity> r10 = com.qinquang.calc.BridgeActivity.class
            r9.<init>(r11, r10)
            java.lang.String r10 = "origIntent"
            r9.putExtra(r10, r6)
            r11.startActivity(r9)
            r11.finish()
        L_0x018d:
            android.widget.TextView r7 = r11.tvInput
            java.lang.String r8 = "Error"
            r7.setText(r8)
        L_0x0194:
            java.lang.String r5 = ""
            r11.input = r5
            r11.operator = r5
            return
        L_0x019b:
            return
        */
        throw new UnsupportedOperationException("Method not decompiled: com.qinquang.calc.MainActivity.onEqual(android.view.View):void");
    }
}
