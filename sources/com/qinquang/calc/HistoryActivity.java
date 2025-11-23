package com.qinquang.calc;

import android.os.Bundle;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.ListView;
import androidx.appcompat.app.AppCompatActivity;
import java.util.List;

public class HistoryActivity extends AppCompatActivity {
    /* access modifiers changed from: protected */
    public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_history);
        HistoryManager historyManager = new HistoryManager(this);
        List<String> history = historyManager.loadHistory();
        ArrayAdapter<String> adapter = new ArrayAdapter<>(this, R.layout.history_item, history);
        ((ListView) findViewById(R.id.lv_history)).setAdapter(adapter);
        findViewById(R.id.btn_clear_history).setOnClickListener(new HistoryActivity$$ExternalSyntheticLambda0(history, historyManager, adapter));
    }

    static /* synthetic */ void lambda$onCreate$0(List history, HistoryManager historyManager, ArrayAdapter adapter, View v) {
        history.clear();
        historyManager.saveHistory("");
        history.clear();
        adapter.notifyDataSetChanged();
    }
}
