package juloo.keyboard2;

import android.content.res.Resources;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.IOException;
import java.io.BufferedReader;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;

public class Emoji
{
  private final KeyValue _kv;

  protected Emoji(String bytecode)
  {
    this._kv = new KeyValue(bytecode, KeyValue.Kind.String, 0, 0);
  }

  public KeyValue kv()
  {
    return _kv;
  }


  private final static List<Emoji> _all = new ArrayList<>();
  private final static List<List<Emoji>> _groups = new ArrayList<>();
  private final static HashMap<String, Emoji> _stringMap = new HashMap<>();

  public static void init(Resources res)
  {
    if (!_all.isEmpty())
      return;

    try
    {
      InputStream inputStream = res.openRawResource(R.raw.emojis);
      BufferedReader reader = new BufferedReader(new InputStreamReader(inputStream));
      String line;

      // Read emoji (until empty line)
      while (!(line = reader.readLine()).isEmpty())
      {
        Emoji e = new Emoji(line);
        _all.add(e);
        _stringMap.put(line, e);
      }

      // Read group indices
      if ((line = reader.readLine()) != null)
      {
        String[] tokens = line.split(" ");
        int last = 0;
        for (int i = 1; i < tokens.length; i++)
        {
          int next = Integer.parseInt(tokens[i]);
          _groups.add(_all.subList(last, next));
          last = next;
        }
        _groups.add(_all.subList(last, _all.size()));
      }
    }
    catch (IOException e) { Logs.exn("Emoji.init() failed", e); }
    addSupplementalEmojis();
  }

  private static void addSupplementalEmojis()
  {
    if (_groups.isEmpty()) return;
    // Copy the existing groups before adding entries: they are subList views.
    for (int i = 0; i < _groups.size(); i++)
      _groups.set(i, new ArrayList<>(_groups.get(i)));
    List<Emoji> group = _groups.get(0);
    String additions = "🫠 🫢 🫣 🫡 🫥 🫨 🙂‍↔️ 🙂‍↕️ 🥹 🫩 🥲 🫶 🫰 🫵 🫱 🫲 🫳 🫴 🫷 🫸 🩷 🩵 🩶 ❤️‍🔥 ❤️‍🩹 🫂 🥷 🫃 🫄 🧑‍🦰 🧑‍🦱 🧑‍🦳 🧑‍🦲 🐦‍🔥 🐦‍⬛ 🪿 🫏 🫎 🪼 🪸 🪻 🪷 🪴 🪾 🫚 🫛 🍋‍🟩 🫐 🫒 🥭 🥥 🫑 🫓 🫔 🫕 🧋 🫖 🫗 🥡 🪭 🪮 🪇 🪈 🛜 🪫 🛞 🛝 🪩 🪬 🪪 🩻 🩼 🧌 🫆 🇮🇩 🇵🇸 🇲🇾 🇸🇬";
    for (String value : additions.split(" "))
    {
      if (_stringMap.containsKey(value)) continue;
      Emoji emoji = new Emoji(value);
      _all.add(emoji);
      _stringMap.put(value, emoji);
      group.add(emoji);
    }
    for (String hand : "👍 👎 👋 ✋ 🤚 👌 🤏 ✌️ 🤞 🤟 🤘 🤙 👈 👉 👆 👇 ☝️ ✊ 👊 🤛 🤜 👏 🙌 👐 🤲 🙏 💪 🫶 🫰 🫵 🫱 🫲 🫳 🫴 🫷 🫸".split(" "))
      for (int tone = 0x1F3FB; tone <= 0x1F3FF; tone++)
      {
        String value = hand.replace("\uFE0F", "") + new String(Character.toChars(tone));
        if (_stringMap.containsKey(value)) continue;
        Emoji emoji = new Emoji(value);
        _all.add(emoji);
        _stringMap.put(value, emoji);
        group.add(emoji);
      }
  }

  public static int getNumGroups()
  {
    return _groups.size();
  }

  public static List<Emoji> getEmojisByGroup(int groupIndex)
  {
    return _groups.get(groupIndex);
  }

  public static Emoji getEmojiByString(String value)
  {
    return _stringMap.get(value);
  }
}
