package juloo.keyboard2;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Arrays;
import android.content.Context;
import java.io.*;
import java.nio.charset.StandardCharsets;

/** Small, offline, Indonesian starter lexicon written for this fork. */
public final class ProWords
{
  private static volatile String[] lexicon;
  private static android.content.SharedPreferences personal;
  private static final java.util.Map<String,Integer> learned = new java.util.HashMap<>();
  public static synchronized void learn(String word) {
    if (personal == null || word == null || word.length() > 100) return;
    if (!word.matches("[\\p{L}]{3,40}") &&
        !word.matches("[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,24}")) return;
    if (!learned.containsKey(word) && learned.size() >= 500) {
      String least = java.util.Collections.min(learned.keySet(), java.util.Comparator.comparingInt(learned::get));
      learned.remove(least); personal.edit().remove(least).apply();
    }
    int n = Math.min(10000, learned.getOrDefault(word,0)+1);
    learned.put(word,n); personal.edit().putInt(word,n).apply();
  }
  public static synchronized List<String> personalSuggestions(String prefix,int limit) {
    ArrayList<String> out = new ArrayList<>();
    if(prefix.length()<2) return out;
    String lower=prefix.toLowerCase(Locale.ROOT);
    for(String w:learned.keySet()) if(w.length()>prefix.length() && w.toLowerCase(Locale.ROOT).startsWith(lower)) out.add(w);
    out.sort((a,b)->{int c=Integer.compare(learned.get(b),learned.get(a));return c==0?a.compareTo(b):c;});
    return new ArrayList<>(out.subList(0,Math.min(limit,out.size())));
  }
  public static synchronized void clearPersonal() {
    learned.clear(); if(personal!=null) personal.edit().clear().apply();
  }


  public static void load(Context context)
  {
    synchronized(ProWords.class) {
      if(personal == null) {
        personal=context.getApplicationContext().getSharedPreferences("iing_personal_words",Context.MODE_PRIVATE);
        for(java.util.Map.Entry<String,?> e:personal.getAll().entrySet())
          if(e.getValue() instanceof Integer) learned.put(e.getKey(),(Integer)e.getValue());
      }
    }
    if (lexicon != null) return;
    Context app = context.getApplicationContext();
    new Thread(() -> {
      try (BufferedReader input = new BufferedReader(new InputStreamReader(
          app.getAssets().open("iing_id_words.tsv"), StandardCharsets.UTF_8)))
      {
        ArrayList<String> lines = new ArrayList<>(15000);
        for (String line; (line = input.readLine()) != null;) lines.add(line);
        lexicon = lines.toArray(new String[0]);
      }
      catch (IOException ignored) {}
    }, "iing-id-lexicon").start();
  }

  private static final String[] WORDS = ("yang saya kamu anda kita kami mereka dia ini itu ada akan sudah belum pernah "
    + "bisa dapat ingin mau perlu harus boleh apakah kenapa karena kalau ketika selama sementara sehingga "
    + "bagaimana dimana kapan siapa mana berapa baik bagus benar cukup sangat masih sudah sampai "
    + "dengan untuk dari pada dalam tanpa tentang antara kepada setelah sebelum bersama melalui "
    + "terima kasih sama maaf tolong selamat pagi siang sore malam besok hari kemarin nanti sekarang "
    + "minggu bulan tahun tadi waktu menit jam sekali kembali lagi juga saja hanya tidak bukan jangan "
    + "mungkin pasti sepertinya makanya supaya semoga senang sehat semangat cepat lambat dekat jauh "
    + "besar kecil panjang pendek baru lama awal akhir selesai mulai pertama terakhir mudah susah "
    + "tolong coba lihat dengar baca tulis ketik kirim simpan hapus salin pindah buka tutup masuk keluar "
    + "aktif nonaktif pilih ganti gunakan pakai ubah sambung sambungkan periksa buat membuat dibuat "
    + "belajar bekerja kerja pekerjaan berjalan jalan pulang pergi datang tunggu menunggu berangkat "
    + "makan minum tidur istirahat mandi bangun rumah kamar dapur pintu jendela sekolah kantor pasar "
    + "teman keluarga orang anak ayah ibu kakak adik saudara tetangga semua beberapa banyak sedikit "
    + "satu dua tiga empat lima enam tujuh delapan sembilan sepuluh nomor angka alamat daerah kota desa "
    + "mohon silakan silahkan iya tidak oke bagus mantap salam sayang cinta rindu kabar kabarnya "
    + "berhasil gagal kesalahan masalah solusi bantuan pilihan bagian halaman gambar video foto suara musik "
    + "pesan balasan chat akun data aplikasi pengaturan keyboard jaringan internet telepon perangkat baterai "
    + "ruang penyimpanan unduh unggah unduhan terbaru pembaruan cadangan pemulihan keamanan privasi "
    + "terhubung terputus koneksi koneksinya perangkatnya aplikasinya berfungsi menggunakan digunakan "
    + "mengirim membaca menulis mengetik menyimpan memilih menghapus membuka menutup mengubah mencoba menjaga "
    + "butuh merasa punya tahu mengerti paham pikir berpikir menurut terlihat rasanya hasil jumlah "
    + "emang banget gimana nggak enggak gak gitu begini begitu kok dong nih deh ya yuk sip "
    + "belanja barang harga uang pembayaran bayar cukup tersedia kosong lengkap warna kualitas ukuran").split(" ");

  private static final String[][] CORRECTIONS = {
    {"terimaksih","terima kasih"}, {"terimakasih","terima kasih"}, {"trimakasih","terima kasih"},
    {"sekrang","sekarang"}, {"sekrg","sekarang"}, {"bagaimna","bagaimana"},
    {"tehnik","teknik"}, {"karna","karena"}, {"kamuh","kamu"}, {"mngkin","mungkin"},
    {"sebelom","sebelum"}, {"setlah","setelah"}, {"apliksi","aplikasi"},
    {"penyimpnan","penyimpanan"}, {"keyboar","keyboard"}, {"jngan","jangan"}, {"tlong","tolong"},
    {"maff","maaf"}, {"kesalhan","kesalahan"}, {"plg","pulang"}, {"koneksiin","sambungkan"}
  };

  public static boolean terminal(String packageName)
  {
    return "com.termux".equals(packageName) ||
      (packageName != null && packageName.startsWith("com.termux."));
  }

  public static String correction(String word)
  {
    if (word.isEmpty()) return null;
    String lower = word.toLowerCase(Locale.ROOT);
    for (String[] pair : CORRECTIONS)
      if (pair[0].equals(lower)) return preserveCase(word, pair[1]);
    return null;
  }

  public static List<String> suggest(String word, int limit)
  {
    ArrayList<String> results = new ArrayList<>();
    if (word.length() < 2 || limit <= 0) return results;
    String lower = word.toLowerCase(Locale.ROOT);
    String corrected = correction(word);
    if (corrected != null) results.add(corrected);
    String[] dictionary = lexicon;
    if (dictionary != null)
    {
      int index = Arrays.binarySearch(dictionary, lower);
      if (index < 0) index = -index - 1;
      ArrayList<String> endings = new ArrayList<>();
      for (; index < dictionary.length && dictionary[index].startsWith(lower); index++)
        if (dictionary[index].indexOf('\t') != lower.length()) endings.add(dictionary[index]);
      endings.sort((a, b) -> Integer.compare(Integer.parseInt(b.substring(b.indexOf('\t') + 1)),
                                              Integer.parseInt(a.substring(a.indexOf('\t') + 1))));
      for (String match : endings)
      {
        if (results.size() >= limit) break;
        String display = preserveCase(word, match.substring(0, match.indexOf('\t')));
        if (!results.contains(display)) results.add(display);
      }
    }
    for (String candidate : WORDS)
    {
      if (results.size() >= limit) break;
      if (!candidate.equals(lower) && candidate.startsWith(lower))
      {
        String display = preserveCase(word, candidate);
        if (!results.contains(display)) results.add(display);
      }
    }
    return results;
  }

  private static String preserveCase(String original, String replacement)
  {
    if (original.equals(original.toUpperCase(Locale.ROOT))) return replacement.toUpperCase(Locale.ROOT);
    return Character.isUpperCase(original.charAt(0))
      ? replacement.substring(0, 1).toUpperCase(Locale.ROOT) + replacement.substring(1) : replacement;
  }
}
