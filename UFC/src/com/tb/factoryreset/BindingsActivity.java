package com.tb.factoryreset;

import android.app.Activity;
import android.graphics.Typeface;
import android.os.Bundle;
import android.view.Gravity;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;
import java.util.ArrayList;
import java.util.List;

/**
 * The keyboard and mouse screen: every control for the chosen game in one list with the key it is
 * bound to, and one place to bind, change or delete it.
 *
 * A key arrives one of two ways: pressed on a real keyboard or mouse, which the bridge forwards to
 * this screen while it is open, or picked from the list on this screen when the bridge is not
 * running. Both write the same value into the same control.
 */
public class BindingsActivity extends Activity {

  private LinearLayout list;
  private TextView head, note;
  private String binding = null;
  private int pickForIndex = -1, pickForSlot = 0;
  private android.view.View currentRoot;

  @Override protected void onCreate(Bundle b) {
    super.onCreate(b);
    LinearLayout root = new LinearLayout(this);
    root.setOrientation(LinearLayout.VERTICAL);
    root.setBackgroundColor(0xFF0B1220);
    root.setPadding(dp(14), dp(14), dp(14), dp(14));

    head = new TextView(this);
    head.setTextColor(0xFFFFFFFF); head.setTextSize(17); head.setTypeface(Typeface.DEFAULT_BOLD);
    root.addView(head, lp(0));

    note = new TextView(this);
    note.setTextColor(0xFFBDC8D8); note.setTextSize(12);
    root.addView(note, lp(6));

    Button game = new Button(this);
    game.setAllCaps(false); game.setText("Change the game");
    game.setOnClickListener(v -> {
      List<String> all = Profiles.known(this);
      if (all.isEmpty()) { toast("No game has controls saved yet"); return; }
      String cur = GameBoost.game(this);
      int at = all.indexOf(cur);
      GameBoost.setGame(this, all.get((at + 1) % all.size()));
      binding = null;
      refresh();
    });
    root.addView(game, lp(8));

    Button back = new Button(this);
    back.setAllCaps(false); back.setText("Back");
    back.setOnClickListener(v -> finish());
    root.addView(back, lp(6));

    list = new LinearLayout(this);
    list.setOrientation(LinearLayout.VERTICAL);
    ScrollView sv = new ScrollView(this);
    sv.addView(list);
    root.addView(sv, new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f));

    currentRoot = root;
    setContentView(root);
    refresh();
  }

  @Override protected void onResume() {
    super.onResume();
    MappingBridge.keySink = (code, down) -> { if (down) runOnUiThread(() -> onKey(code)); };
    refresh();
  }

  @Override protected void onPause() {
    MappingBridge.keySink = null;
    super.onPause();
  }

  private void onKey(int code) {
    if (binding == null) { note.setText("Key " + Keys.label(code) + " pressed. Nothing was waiting for it: tap Change first."); return; }
    applyKey(code);
  }

  private void applyKey(int code) {
    String pkg = Target.pkg(this);
    if (pkg == null || pkg.isEmpty()) { note.setText(Target.note(this)); return; }
    String[] f = binding == null ? new String[]{"ctrl", String.valueOf(pickForIndex), String.valueOf(pickForSlot)} : binding.split("\\|");
    int idx, slot;
    try { idx = Integer.parseInt(f[1]); slot = Integer.parseInt(f[2]); } catch (Throwable e) { binding = null; refresh(); return; }
    List<Controls.C> all = Controls.load(this, pkg);
    if (idx < 0 || idx >= all.size()) { binding = null; refresh(); return; }
    Controls.C c = all.get(idx);
    c.keys[Math.min(3, slot)] = code;
    Controls.save(this, pkg, all);
    if (MappingBridge.running()) MappingBridge.push(this, pkg);
    binding = null;
    Activator.log("Binding screen: " + pkg + " " + Controls.line(c));
    setContentView(currentRoot);
    toast(Controls.SHORT[c.type] + " is now " + Keys.label(code));
    refresh();
  }

  private void refresh() {
    String pkg = Target.pkg(this);
    if (list == null) return;
    list.removeAllViews();
    if (pkg == null || pkg.isEmpty()) {
      head.setText("Nothing to bind yet");
      note.setText(Target.note(this));
      return;
    }
    head.setText(Profiles.label(this, pkg));
    String fell = Target.fellBack(this) ? Target.note(this) + "\n" : "";
    note.setText(fell + (MappingBridge.running()
      ? "Tap Change, then press the key or mouse button. Or tap Pick a key and choose one from the list. Every change is saved for this game at once."
      : "The bridge is not running, so a real key press cannot be read here. Tap Pick a key instead; it is saved the same way."));
    List<Controls.C> all = Controls.load(this, pkg);
    if (all.isEmpty()) {
      TextView t = new TextView(this);
      t.setText("This game has no controls yet. Place them in the drawer over the game, then come back here to bind the keys.");
      t.setTextColor(0xFFBDC8D8); t.setTextSize(12);
      list.addView(t, lp(6));
      return;
    }
    for (int i = 0; i < all.size(); i++) {
      final int idx = i;
      Controls.C c = all.get(i);
      LinearLayout card = new LinearLayout(this);
      card.setOrientation(LinearLayout.VERTICAL);
      card.setBackgroundColor(0xFF16233A);
      card.setPadding(dp(10), dp(8), dp(10), dp(8));

      TextView title = new TextView(this);
      title.setText(Controls.SHORT[c.type] + "  " + Controls.keysText(c));
      title.setTextColor(0xFFFFFFFF); title.setTextSize(14); title.setTypeface(Typeface.DEFAULT_BOLD);
      card.addView(title);

      TextView where = new TextView(this);
      where.setText(Controls.line(c));
      where.setTextColor(0xFF9FB0C6); where.setTextSize(11);
      card.addView(where);

      LinearLayout row = new LinearLayout(this);
      row.setOrientation(LinearLayout.HORIZONTAL);
      row.setGravity(Gravity.CENTER_VERTICAL);

      Button change = new Button(this);
      change.setAllCaps(false); change.setText(c.isPad() ? "Change the four pad keys" : "Change");
      change.setOnClickListener(v -> startBind(idx, 0));
      row.addView(change);

      Button pick = new Button(this);
      pick.setAllCaps(false); pick.setText("Pick a key");
      pick.setOnClickListener(v -> openPicker(idx, 0));
      row.addView(pick);

      Button del = new Button(this);
      del.setAllCaps(false); del.setText("Delete");
      del.setOnClickListener(v -> {
        List<Controls.C> now = Controls.load(this, pkg);
        if (idx < now.size()) now.remove(idx);
        Controls.save(this, pkg, now);
        if (MappingBridge.running()) MappingBridge.push(this, pkg);
        toast("Deleted");
        refresh();
      });
      row.addView(del);
      card.addView(row);

      list.addView(card, lp(8));
    }
  }

  private void startBind(int idx, int slot) {
    if (!MappingBridge.running()) {
      note.setText("The bridge is not running, so a real key press cannot be read. Pick a key from the list instead.");
      openPicker(idx, slot);
      return;
    }
    binding = "ctrl|" + idx + "|" + slot;
    note.setText("Press the key or mouse button now.");
  }

  private void openPicker(final int idx, final int slot) {
    pickForIndex = idx; pickForSlot = slot;
    final List<String> names = new ArrayList<>();
    final List<Integer> codes = new ArrayList<>();
    for (int k = android.view.KeyEvent.KEYCODE_A; k <= android.view.KeyEvent.KEYCODE_Z; k++) { codes.add(k); names.add(Keys.label(k)); }
    for (int k = android.view.KeyEvent.KEYCODE_0; k <= android.view.KeyEvent.KEYCODE_9; k++) { codes.add(k); names.add(Keys.label(k)); }
    int[] extra = {android.view.KeyEvent.KEYCODE_SPACE, android.view.KeyEvent.KEYCODE_ENTER, android.view.KeyEvent.KEYCODE_TAB,
      android.view.KeyEvent.KEYCODE_SHIFT_LEFT, android.view.KeyEvent.KEYCODE_CTRL_LEFT, android.view.KeyEvent.KEYCODE_ALT_LEFT,
      android.view.KeyEvent.KEYCODE_ESCAPE, android.view.KeyEvent.KEYCODE_FORWARD_DEL, android.view.KeyEvent.KEYCODE_DPAD_UP,
      android.view.KeyEvent.KEYCODE_DPAD_DOWN, android.view.KeyEvent.KEYCODE_DPAD_LEFT, android.view.KeyEvent.KEYCODE_DPAD_RIGHT};
    for (int k : extra) { codes.add(k); names.add(Keys.label(k)); }

    LinearLayout box = new LinearLayout(this);
    box.setOrientation(LinearLayout.VERTICAL);
    box.setBackgroundColor(0xFF0B1220);
    box.setPadding(dp(12), dp(12), dp(12), dp(12));
    TextView t = new TextView(this);
    t.setText("Pick the key for this control");
    t.setTextColor(0xFFFFFFFF); t.setTextSize(15); t.setTypeface(Typeface.DEFAULT_BOLD);
    box.addView(t);
    LinearLayout grid = new LinearLayout(this);
    grid.setOrientation(LinearLayout.VERTICAL);
    ScrollView sv = new ScrollView(this);
    sv.addView(grid);
    box.addView(sv, new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f));
    Button close = new Button(this);
    close.setAllCaps(false); close.setText("Cancel");
    close.setOnClickListener(v -> setContentView(currentRoot));
    box.addView(close);
    for (int i = 0; i < codes.size(); i += 5) {
      LinearLayout row = new LinearLayout(this);
      row.setOrientation(LinearLayout.HORIZONTAL);
      for (int j = i; j < Math.min(codes.size(), i + 5); j++) {
        final int code = codes.get(j);
        Button k = new Button(this);
        k.setAllCaps(false); k.setText(names.get(j));
        k.setOnClickListener(v -> { binding = "ctrl|" + pickForIndex + "|" + pickForSlot; applyKey(code); });
        row.addView(k, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
      }
      grid.addView(row);
    }
    setContentView(box);
  }

  private LinearLayout.LayoutParams lp(int top) {
    LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
    p.topMargin = dp(top);
    return p;
  }

  private int dp(int v) { return (int) (v * getResources().getDisplayMetrics().density); }

  private void toast(String s) {
    Toast.makeText(this, s, Toast.LENGTH_SHORT).show();
    if (note != null) note.setText(s);
  }
}
