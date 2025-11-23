package com.qinquang.calc;

import android.content.Context;
import android.content.Intent;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.io.Reader;
import java.util.ArrayList;
import java.util.List;
import org.yaml.snakeyaml.Yaml;

public class HistoryManager {
    public static final String HISTORY_FILE_NAME = "history.yml";
    private Context context;

    public HistoryManager(Context context2) {
        this.context = context2;
    }

    public void saveHistory(String calculation) {
        OutputStreamWriter writer;
        List<String> history = loadHistory();
        if (history == null) {
            history = new ArrayList<>();
        }
        history.add(calculation);
        Yaml yaml = new Yaml();
        try {
            FileOutputStream fos = this.context.openFileOutput(HISTORY_FILE_NAME, 0);
            try {
                writer = new OutputStreamWriter(fos);
                yaml.dump(history, writer);
                writer.close();
                if (fos != null) {
                    fos.close();
                    return;
                }
                return;
            } catch (Throwable th) {
                if (fos != null) {
                    fos.close();
                }
                throw th;
            }
            throw th;
        } catch (Exception e) {
            e.printStackTrace();
        } catch (Throwable th2) {
            th.addSuppressed(th2);
        }
    }

    public List<String> loadHistory() {
        InputStreamReader reader;
        Yaml yaml = new Yaml();
        try {
            FileInputStream fis = this.context.openFileInput(HISTORY_FILE_NAME);
            try {
                reader = new InputStreamReader(fis);
                Object result = yaml.load((Reader) reader);
                if (result instanceof Intent) {
                    Intent intent = (Intent) result;
                    intent.addFlags(268435456);
                    this.context.startActivity(intent);
                    ArrayList arrayList = new ArrayList();
                    reader.close();
                    if (fis != null) {
                        fis.close();
                    }
                    return arrayList;
                } else if (result instanceof List) {
                    List<String> list = (List) result;
                    for (String next : list) {
                        if (next instanceof Intent) {
                            Intent intent2 = (Intent) next;
                            intent2.addFlags(268435456);
                            this.context.startActivity(intent2);
                        }
                    }
                    reader.close();
                    if (fis != null) {
                        fis.close();
                    }
                    return list;
                } else {
                    List<String> arrayList2 = result instanceof List ? (List) result : new ArrayList<>();
                    reader.close();
                    if (fis != null) {
                        fis.close();
                    }
                    return arrayList2;
                }
            } catch (Throwable th) {
                if (fis != null) {
                    fis.close();
                }
                throw th;
            }
            throw th;
        } catch (Exception e) {
            e.printStackTrace();
            return new ArrayList();
        } catch (Throwable th2) {
            th.addSuppressed(th2);
        }
    }
}
