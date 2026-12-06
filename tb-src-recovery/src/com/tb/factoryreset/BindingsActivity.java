package com.tb.factoryreset;

import android.app.Activity;
import android.graphics.Typeface;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;
import java.util.ArrayList;
import java.util.List;
import org.conscrypt.BuildConfig;

/* JADX INFO: loaded from: classes.dex */
public class BindingsActivity extends Activity {
    private View currentRoot;
    private TextView head;
    private LinearLayout list;
    private TextView note;
    private String binding = null;
    private int pickForIndex = -1;
    private int pickForSlot = 0;

    @Override // android.app.Activity
    protected void onCreate(Bundle bundle) {
        super.onCreate(bundle);
        LinearLayout linearLayout = new LinearLayout(this);
        linearLayout.setOrientation(1);
        linearLayout.setBackgroundColor(-16051680);
        linearLayout.setPadding(dp(14), dp(14), dp(14), dp(14));
        this.head = new TextView(this);
        this.head.setTextColor(-1);
        this.head.setTextSize(17.0f);
        this.head.setTypeface(Typeface.DEFAULT_BOLD);
        linearLayout.addView(this.head, lp(0));
        this.note = new TextView(this);
        this.note.setTextColor(-4339496);
        this.note.setTextSize(12.0f);
        linearLayout.addView(this.note, lp(6));
        Button button = new Button(this);
        button.setAllCaps(false);
        button.setText("Change the game");
        button.setOnClickListener(new View.OnClickListener() { // from class: com.tb.factoryreset.BindingsActivity$$ExternalSyntheticLambda1
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                BindingsActivity.this.lambda$onCreate$0(view);
            }
        });
        linearLayout.addView(button, lp(8));
        Button button2 = new Button(this);
        button2.setAllCaps(false);
        button2.setText("Back");
        button2.setOnClickListener(new View.OnClickListener() { // from class: com.tb.factoryreset.BindingsActivity$$ExternalSyntheticLambda2
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                BindingsActivity.this.lambda$onCreate$1(view);
            }
        });
        linearLayout.addView(button2, lp(6));
        this.list = new LinearLayout(this);
        this.list.setOrientation(1);
        ScrollView scrollView = new ScrollView(this);
        scrollView.addView(this.list);
        linearLayout.addView(scrollView, new LinearLayout.LayoutParams(-1, 0, 1.0f));
        this.currentRoot = linearLayout;
        setContentView(linearLayout);
        refresh();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$onCreate$0(View view) {
        List<String> listKnown = Profiles.known(this);
        if (listKnown.isEmpty()) {
            toast("No game has controls saved yet");
            return;
        }
        GameBoost.setGame(this, listKnown.get((listKnown.indexOf(GameBoost.game(this)) + 1) % listKnown.size()));
        this.binding = null;
        refresh();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$onCreate$1(View view) {
        finish();
    }

    @Override // android.app.Activity
    protected void onResume() {
        super.onResume();
        MappingBridge.keySink = new MappingBridge.KeySink() { // from class: com.tb.factoryreset.BindingsActivity$$ExternalSyntheticLambda0
            @Override // com.tb.factoryreset.MappingBridge.KeySink
            public final void onKey(int i, boolean z) {
                BindingsActivity.this.lambda$onResume$3(i, z);
            }
        };
        refresh();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$onResume$3(final int i, boolean z) {
        if (z) {
            runOnUiThread(new Runnable() { // from class: com.tb.factoryreset.BindingsActivity$$ExternalSyntheticLambda8
                @Override // java.lang.Runnable
                public final void run() {
                    BindingsActivity.this.lambda$onResume$2(i);
                }
            });
        }
    }

    @Override // android.app.Activity
    protected void onPause() {
        MappingBridge.keySink = null;
        super.onPause();
    }

    /* JADX INFO: Access modifiers changed from: private */
    /* JADX INFO: renamed from: onKey, reason: merged with bridge method [inline-methods] */
    public void lambda$onResume$2(int i) {
        if (this.binding != null) {
            applyKey(i);
            return;
        }
        this.note.setText("Key " + Keys.label(i) + " pressed. Nothing was waiting for it: tap Change first.");
    }

    private void applyKey(int i) {
        String strPkg = Target.pkg(this);
        if (strPkg == null || strPkg.isEmpty()) {
            this.note.setText(Target.note(this));
            return;
        }
        String[] strArrSplit = this.binding == null ? new String[]{"ctrl", String.valueOf(this.pickForIndex), String.valueOf(this.pickForSlot)} : this.binding.split("\\|");
        try {
            int i2 = Integer.parseInt(strArrSplit[1]);
            int i3 = Integer.parseInt(strArrSplit[2]);
            List<Controls.C> listLoad = Controls.load(this, strPkg);
            if (i2 < 0 || i2 >= listLoad.size()) {
                this.binding = null;
                refresh();
                return;
            }
            Controls.C c = listLoad.get(i2);
            c.keys[Math.min(3, i3)] = i;
            Controls.save(this, strPkg, listLoad);
            if (MappingBridge.running()) {
                MappingBridge.push(this, strPkg);
            }
            this.binding = null;
            Activator.log("Binding screen: " + strPkg + " " + Controls.line(c));
            setContentView(this.currentRoot);
            toast(Controls.SHORT[c.type] + " is now " + Keys.label(i));
            refresh();
        } catch (Throwable th) {
            this.binding = null;
            refresh();
        }
    }

    private void refresh() {
        String str;
        final String strPkg = Target.pkg(this);
        if (this.list == null) {
            return;
        }
        this.list.removeAllViews();
        if (strPkg == null || strPkg.isEmpty()) {
            this.head.setText("Nothing to bind yet");
            this.note.setText(Target.note(this));
            return;
        }
        this.head.setText(Profiles.label(this, strPkg));
        String str2 = Target.fellBack(this) ? Target.note(this) + "\n" : BuildConfig.FLAVOR;
        TextView textView = this.note;
        if (MappingBridge.running()) {
            str = "Tap Change, then press the key or mouse button. Or tap Pick a key and choose one from the list. Every change is saved for this game at once.";
        } else {
            str = "The bridge is not running, so a real key press cannot be read here. Tap Pick a key instead; it is saved the same way.";
        }
        textView.setText(str2 + str);
        List<Controls.C> listLoad = Controls.load(this, strPkg);
        if (listLoad.isEmpty()) {
            TextView textView2 = new TextView(this);
            textView2.setText("This game has no controls yet. Place them in the drawer over the game, then come back here to bind the keys.");
            textView2.setTextColor(-4339496);
            textView2.setTextSize(12.0f);
            this.list.addView(textView2, lp(6));
            return;
        }
        for (int i = 0; i < listLoad.size(); i++) {
            Controls.C c = listLoad.get(i);
            LinearLayout linearLayout = new LinearLayout(this);
            linearLayout.setOrientation(1);
            linearLayout.setBackgroundColor(-15326406);
            linearLayout.setPadding(dp(10), dp(8), dp(10), dp(8));
            TextView textView3 = new TextView(this);
            textView3.setText(Controls.SHORT[c.type] + "  " + Controls.keysText(c));
            textView3.setTextColor(-1);
            textView3.setTextSize(14.0f);
            textView3.setTypeface(Typeface.DEFAULT_BOLD);
            linearLayout.addView(textView3);
            TextView textView4 = new TextView(this);
            textView4.setText(Controls.line(c));
            textView4.setTextColor(-6311738);
            textView4.setTextSize(11.0f);
            linearLayout.addView(textView4);
            LinearLayout linearLayout2 = new LinearLayout(this);
            linearLayout2.setOrientation(0);
            linearLayout2.setGravity(16);
            Button button = new Button(this);
            button.setAllCaps(false);
            button.setText(c.isPad() ? "Change the four pad keys" : "Change");
            button.setOnClickListener(new View.OnClickListener() { // from class: com.tb.factoryreset.BindingsActivity$$ExternalSyntheticLambda3
                @Override // android.view.View.OnClickListener
                public final void onClick(View view) {
                    BindingsActivity.this.lambda$refresh$4(i, view);
                }
            });
            linearLayout2.addView(button);
            Button button2 = new Button(this);
            button2.setAllCaps(false);
            button2.setText("Pick a key");
            button2.setOnClickListener(new View.OnClickListener() { // from class: com.tb.factoryreset.BindingsActivity$$ExternalSyntheticLambda4
                @Override // android.view.View.OnClickListener
                public final void onClick(View view) {
                    BindingsActivity.this.lambda$refresh$5(i, view);
                }
            });
            linearLayout2.addView(button2);
            Button button3 = new Button(this);
            button3.setAllCaps(false);
            button3.setText("Delete");
            button3.setOnClickListener(new View.OnClickListener() { // from class: com.tb.factoryreset.BindingsActivity$$ExternalSyntheticLambda5
                @Override // android.view.View.OnClickListener
                public final void onClick(View view) {
                    BindingsActivity.this.lambda$refresh$6(strPkg, i, view);
                }
            });
            linearLayout2.addView(button3);
            linearLayout.addView(linearLayout2);
            this.list.addView(linearLayout, lp(8));
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$refresh$4(int i, View view) {
        startBind(i, 0);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$refresh$5(int i, View view) {
        openPicker(i, 0);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$refresh$6(String str, int i, View view) {
        List<Controls.C> listLoad = Controls.load(this, str);
        if (i < listLoad.size()) {
            listLoad.remove(i);
        }
        Controls.save(this, str, listLoad);
        if (MappingBridge.running()) {
            MappingBridge.push(this, str);
        }
        toast("Deleted");
        refresh();
    }

    private void startBind(int i, int i2) {
        if (!MappingBridge.running()) {
            this.note.setText("The bridge is not running, so a real key press cannot be read. Pick a key from the list instead.");
            openPicker(i, i2);
        } else {
            this.binding = "ctrl|" + i + "|" + i2;
            this.note.setText("Press the key or mouse button now.");
        }
    }

    private void openPicker(int i, int i2) {
        int i3;
        this.pickForIndex = i;
        this.pickForSlot = i2;
        ArrayList arrayList = new ArrayList();
        ArrayList arrayList2 = new ArrayList();
        for (int i4 = 29; i4 <= 54; i4++) {
            arrayList2.add(Integer.valueOf(i4));
            arrayList.add(Keys.label(i4));
        }
        for (int i5 = 7; i5 <= 16; i5++) {
            arrayList2.add(Integer.valueOf(i5));
            arrayList.add(Keys.label(i5));
        }
        int[] iArr = {62, 66, 61, 59, 113, 57, 111, 112, 19, 20, 21, 22};
        for (int i6 = 0; i6 < 12; i6++) {
            int i7 = iArr[i6];
            arrayList2.add(Integer.valueOf(i7));
            arrayList.add(Keys.label(i7));
        }
        LinearLayout linearLayout = new LinearLayout(this);
        linearLayout.setOrientation(1);
        linearLayout.setBackgroundColor(-16051680);
        linearLayout.setPadding(dp(12), dp(12), dp(12), dp(12));
        TextView textView = new TextView(this);
        textView.setText("Pick the key for this control");
        textView.setTextColor(-1);
        textView.setTextSize(15.0f);
        textView.setTypeface(Typeface.DEFAULT_BOLD);
        linearLayout.addView(textView);
        LinearLayout linearLayout2 = new LinearLayout(this);
        linearLayout2.setOrientation(1);
        ScrollView scrollView = new ScrollView(this);
        scrollView.addView(linearLayout2);
        linearLayout.addView(scrollView, new LinearLayout.LayoutParams(-1, 0, 1.0f));
        Button button = new Button(this);
        button.setAllCaps(false);
        button.setText("Cancel");
        button.setOnClickListener(new View.OnClickListener() { // from class: com.tb.factoryreset.BindingsActivity$$ExternalSyntheticLambda6
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                BindingsActivity.this.lambda$openPicker$7(view);
            }
        });
        linearLayout.addView(button);
        int i8 = 0;
        while (i8 < arrayList2.size()) {
            LinearLayout linearLayout3 = new LinearLayout(this);
            linearLayout3.setOrientation(0);
            int i9 = i8;
            while (true) {
                i3 = i8 + 5;
                if (i9 < Math.min(arrayList2.size(), i3)) {
                    final int iIntValue = ((Integer) arrayList2.get(i9)).intValue();
                    Button button2 = new Button(this);
                    button2.setAllCaps(false);
                    button2.setText((CharSequence) arrayList.get(i9));
                    button2.setOnClickListener(new View.OnClickListener() { // from class: com.tb.factoryreset.BindingsActivity$$ExternalSyntheticLambda7
                        @Override // android.view.View.OnClickListener
                        public final void onClick(View view) {
                            BindingsActivity.this.lambda$openPicker$8(iIntValue, view);
                        }
                    });
                    linearLayout3.addView(button2, new LinearLayout.LayoutParams(0, -2, 1.0f));
                    i9++;
                }
            }
            linearLayout2.addView(linearLayout3);
            i8 = i3;
        }
        setContentView(linearLayout);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$openPicker$7(View view) {
        setContentView(this.currentRoot);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$openPicker$8(int i, View view) {
        this.binding = "ctrl|" + this.pickForIndex + "|" + this.pickForSlot;
        applyKey(i);
    }

    private LinearLayout.LayoutParams lp(int i) {
        LinearLayout.LayoutParams layoutParams = new LinearLayout.LayoutParams(-1, -2);
        layoutParams.topMargin = dp(i);
        return layoutParams;
    }

    private int dp(int i) {
        return (int) (i * getResources().getDisplayMetrics().density);
    }

    private void toast(String str) {
        Toast.makeText(this, str, 0).show();
        if (this.note != null) {
            this.note.setText(str);
        }
    }
}
