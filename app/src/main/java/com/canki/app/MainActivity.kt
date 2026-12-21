package com.canki.app

import android.content.Context
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.json.JSONArray
import org.json.JSONObject

private const val CANKI_PREFS = "canki_local_store_v1"
private const val KEY_KAYITLAR = "canki_haftalik_kayitlar_v1"
private const val KEY_TATILLER = "canki_tatiller_v1"

private val GUNLER = listOf(
    "Pazartesi",
    "Salı",
    "Çarşamba",
    "Perşembe",
    "Cuma",
    "Cumartesi",
    "Pazar"
)

private val ORTAOKUL_DERSLERI = listOf(
    "Türkçe",
    "Matematik",
    "Fen Bilimleri",
    "Sosyal Bilgiler",
    "İngilizce",
    "Din Kültürü ve Ahlak Bilgisi",
    "Bilişim Teknolojileri",
    "Görsel Sanatlar",
    "Müzik",
    "Beden Eğitimi ve Spor"
)

private val CALISMA_TURLERI = listOf(
    "Ders",
    "Soru Çözme",
    "Etüt",
    "Tekrar"
)

private val TATIL_TURLERI = listOf(
    "Karne Günü",
    "Yarıyıl Tatili",
    "Ara Tatil",
    "Tatil"
)

data class DersKaydi(
    val id: String,
    val gun: String,
    val saat: String,
    val ders: String,
    val tur: String,
    val notMetni: String,
    val tamamlandi: Boolean
)

data class TatilGunu(
    val id: String,
    val gun: String,
    val tur: String,
    val aciklama: String
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            CankiTema {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = Color(0xFFF6F8FB)
                ) {
                    CankiEkrani()
                }
            }
        }
    }
}

@Composable
fun CankiTema(content: @Composable () -> Unit) {
    val renkler = lightColorScheme(
        primary = Color(0xFF2563EB),
        onPrimary = Color.White,
        primaryContainer = Color(0xFFDBEAFE),
        onPrimaryContainer = Color(0xFF1E3A8A),
        secondary = Color(0xFF0D9488),
        secondaryContainer = Color(0xFFCCFBF1),
        onSecondaryContainer = Color(0xFF134E4A),
        background = Color(0xFFF6F8FB),
        surface = Color.White,
        onSurface = Color(0xFF0F172A),
        surfaceVariant = Color(0xFFEFF3F8),
        onSurfaceVariant = Color(0xFF475569),
        error = Color(0xFFDC2626)
    )
    MaterialTheme(colorScheme = renkler, content = content)
}

@Composable
fun CankiEkrani() {
    val context = LocalContext.current
    var kayitlar by remember { mutableStateOf(kayitlariYukle(context)) }
    var tatiller by remember { mutableStateOf(tatilleriYukle(context)) }

    var seciliSekme by remember { mutableIntStateOf(0) }
    var seciliGun by remember { mutableStateOf("Pazartesi") }

    var seciliDers by remember { mutableStateOf(ORTAOKUL_DERSLERI.first()) }
    var seciliTur by remember { mutableStateOf("Ders") }
    var saatGirdisi by remember { mutableStateOf("18:00") }
    var notGirdisi by remember { mutableStateOf("") }

    var cakismaMesaji by remember { mutableStateOf<String?>(null) }
    var bekleyenKayit by remember { mutableStateOf<DersKaydi?>(null) }

    var tatilGunu by remember { mutableStateOf("Cuma") }
    var tatilTuru by remember { mutableStateOf("Karne Günü") }
    var tatilAciklama by remember { mutableStateOf("") }

    fun kayitEkle(yeni: DersKaydi) {
        kayitlar = (listOf(yeni) + kayitlar).sortedWith(
            compareBy(
                { GUNLER.indexOf(it.gun).takeIf { i -> i >= 0 } ?: 99 },
                { saatDakika(it.saat) }
            )
        )
        kayitlariKaydet(context, kayitlar)
    }

    fun ekleTiklandi() {
        val saatTemiz = saatGirdisi.trim()
        val yeni = DersKaydi(
            id = System.currentTimeMillis().toString(),
            gun = seciliGun,
            saat = saatTemiz,
            ders = seciliDers,
            tur = seciliTur,
            notMetni = notGirdisi.trim(),
            tamamlandi = false
        )

        val oGunTatil = tatiller.any { it.gun == seciliGun }
        val cakisan = if (!oGunTatil && saatTemiz.isNotEmpty()) {
            kayitlar.filter { it.gun == seciliGun && saatlerCakisiyor(it.saat, saatTemiz) }
        } else {
            emptyList()
        }

        if (cakisan.isNotEmpty()) {
            val ilk = cakisan.first()
            bekleyenKayit = yeni
            cakismaMesaji = "$seciliGun günü ${ilk.saat} civarında \"${ilk.ders} (${ilk.tur})\" kayıtlı. Yine de eklensin mi?"
        } else {
            kayitEkle(yeni)
            notGirdisi = ""
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp, vertical = 14.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    text = "Canki",
                    fontSize = 26.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF0F172A)
                )
                Text(
                    text = "Ortaokul Programı • Çevrimdışı & Yerel",
                    fontSize = 12.sp,
                    color = Color(0xFF64748B)
                )
            }
            Surface(
                color = Color(0xFFDCFCE7),
                shape = RoundedCornerShape(999.dp)
            ) {
                Text(
                    text = "İzin Yok",
                    color = Color(0xFF166534),
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                )
            }
        }

        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 14.dp)
        ) {
            SekmeButonu("Haftalık", seciliSekme == 0, Modifier.weight(1f)) { seciliSekme = 0 }
            SekmeButonu("Ders Ekle", seciliSekme == 1, Modifier.weight(1f)) { seciliSekme = 1 }
            SekmeButonu("Karne / Tatil", seciliSekme == 2, Modifier.weight(1f)) { seciliSekme = 2 }
        }

        when (seciliSekme) {
            0 -> {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(bottom = 12.dp)
                ) {
                    GUNLER.forEach { gun ->
                        FilterChip(
                            selected = seciliGun == gun,
                            onClick = { seciliGun = gun },
                            label = { Text(gun, fontSize = 12.sp) }
                        )
                    }
                }

                val gununTatilleri = tatiller.filter { it.gun == seciliGun }
                val gununKayitlari = kayitlar.filter { it.gun == seciliGun }

                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    if (gununTatilleri.isNotEmpty()) {
                        items(gununTatilleri, key = { it.id }) { tatil ->
                            Card(
                                colors = CardDefaults.cardColors(containerColor = Color(0xFFFEF3C7)),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(14.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = tatil.tur,
                                            fontWeight = FontWeight.Bold,
                                            color = Color(0xFF92400E),
                                            fontSize = 15.sp
                                        )
                                        Text(
                                            text = if (tatil.aciklama.isNotEmpty()) tatil.aciklama else "Bu gün uyarı kapalı • Tatil günü",
                                            color = Color(0xFFB45309),
                                            fontSize = 12.sp
                                        )
                                    }
                                    TextButton(onClick = {
                                        tatiller = tatiller.filterNot { it.id == tatil.id }
                                        tatilleriKaydet(context, tatiller)
                                    }) {
                                        Text("Kaldır", color = Color(0xFF92400E), fontSize = 12.sp)
                                    }
                                }
                            }
                        }
                    }

                    if (gununKayitlari.isEmpty()) {
                        item {
                            Card(
                                colors = CardDefaults.cardColors(containerColor = Color.White),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(28.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = if (gununTatilleri.isNotEmpty()) {
                                            "$seciliGun tatil/karne günü. Dilersen 'Ders Ekle' sekmesinden plan ekleyebilirsin."
                                        } else {
                                            "$seciliGun için henüz kayıt yok.\n'Ders Ekle' sekmesinden ders, soru çözme veya etüt ekleyebilirsin."
                                        },
                                        color = Color(0xFF64748B),
                                        fontSize = 14.sp
                                    )
                                }
                            }
                        }
                    } else {
                        items(gununKayitlari, key = { it.id }) { item ->
                            DersKaydiKarti(
                                item = item,
                                onToggle = {
                                    kayitlar = kayitlar.map {
                                        if (it.id == item.id) it.copy(tamamlandi = !it.tamamlandi) else it
                                    }
                                    kayitlariKaydet(context, kayitlar)
                                },
                                onDelete = {
                                    kayitlar = kayitlar.filterNot { it.id == item.id }
                                    kayitlariKaydet(context, kayitlar)
                                }
                            )
                        }
                    }
                }
            }

            1 -> {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    item {
                        Card(
                            colors = CardDefaults.cardColors(containerColor = Color.White),
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(16.dp)) {
                                Text(
                                    text = "Gün Seç",
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = Color(0xFF334155)
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .horizontalScroll(rememberScrollState())
                                ) {
                                    GUNLER.forEach { gun ->
                                        FilterChip(
                                            selected = seciliGun == gun,
                                            onClick = { seciliGun = gun },
                                            label = { Text(gun, fontSize = 12.sp) }
                                        )
                                    }
                                }

                                Spacer(modifier = Modifier.height(12.dp))
                                Text(
                                    text = "Ortaokul Dersi",
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = Color(0xFF334155)
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .horizontalScroll(rememberScrollState())
                                ) {
                                    ORTAOKUL_DERSLERI.forEach { ders ->
                                        FilterChip(
                                            selected = seciliDers == ders,
                                            onClick = { seciliDers = ders },
                                            label = { Text(ders, fontSize = 12.sp) }
                                        )
                                    }
                                }

                                Spacer(modifier = Modifier.height(12.dp))
                                Text(
                                    text = "Çalışma Türü",
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = Color(0xFF334155)
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .horizontalScroll(rememberScrollState())
                                ) {
                                    CALISMA_TURLERI.forEach { tur ->
                                        FilterChip(
                                            selected = seciliTur == tur,
                                            onClick = { seciliTur = tur },
                                            label = { Text(tur, fontSize = 12.sp) }
                                        )
                                    }
                                }

                                Spacer(modifier = Modifier.height(12.dp))
                                OutlinedTextField(
                                    value = saatGirdisi,
                                    onValueChange = { saatGirdisi = it },
                                    label = { Text("Saat (ör. 18:00)") },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth()
                                )

                                Spacer(modifier = Modifier.height(10.dp))
                                OutlinedTextField(
                                    value = notGirdisi,
                                    onValueChange = { notGirdisi = it },
                                    label = { Text("Konu / soru sayısı / etüt notu (isteğe bağlı)") },
                                    maxLines = 2,
                                    modifier = Modifier.fillMaxWidth()
                                )

                                Spacer(modifier = Modifier.height(14.dp))
                                Button(
                                    onClick = { ekleTiklandi() },
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(12.dp)
                                ) {
                                    Text("Programa Ekle", fontWeight = FontWeight.SemiBold)
                                }
                            }
                        }
                    }
                }
            }

            else -> {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    item {
                        Card(
                            colors = CardDefaults.cardColors(containerColor = Color.White),
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(16.dp)) {
                                Text(
                                    text = "Karne veya Tatil Günü Ekle",
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFF0F172A)
                                )
                                Text(
                                    text = "Bu günlerde ders/saat uyarısı verilmez.",
                                    fontSize = 12.sp,
                                    color = Color(0xFF64748B)
                                )

                                Spacer(modifier = Modifier.height(10.dp))
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .horizontalScroll(rememberScrollState())
                                ) {
                                    GUNLER.forEach { gun ->
                                        FilterChip(
                                            selected = tatilGunu == gun,
                                            onClick = { tatilGunu = gun },
                                            label = { Text(gun, fontSize = 12.sp) }
                                        )
                                    }
                                }

                                Spacer(modifier = Modifier.height(10.dp))
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .horizontalScroll(rememberScrollState())
                                ) {
                                    TATIL_TURLERI.forEach { tur ->
                                        FilterChip(
                                            selected = tatilTuru == tur,
                                            onClick = { tatilTuru = tur },
                                            label = { Text(tur, fontSize = 12.sp) }
                                        )
                                    }
                                }

                                Spacer(modifier = Modifier.height(10.dp))
                                OutlinedTextField(
                                    value = tatilAciklama,
                                    onValueChange = { tatilAciklama = it },
                                    label = { Text("Kısa not (isteğe bağlı)") },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth()
                                )

                                Spacer(modifier = Modifier.height(12.dp))
                                Button(
                                    onClick = {
                                        val yeniTatil = TatilGunu(
                                            id = System.currentTimeMillis().toString(),
                                            gun = tatilGunu,
                                            tur = tatilTuru,
                                            aciklama = tatilAciklama.trim()
                                        )
                                        tatiller = listOf(yeniTatil) + tatiller
                                        tatilleriKaydet(context, tatiller)
                                        tatilAciklama = ""
                                        seciliGun = tatilGunu
                                        seciliSekme = 0
                                    },
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(12.dp)
                                ) {
                                    Text("Tatil Günü Kaydet", fontWeight = FontWeight.SemiBold)
                                }
                            }
                        }
                    }

                    items(tatiller, key = { it.id }) { tatil ->
                        Card(
                            colors = CardDefaults.cardColors(containerColor = Color(0xFFFEF3C7)),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "${tatil.gun} • ${tatil.tur}",
                                        fontWeight = FontWeight.Bold,
                                        color = Color(0xFF92400E),
                                        fontSize = 14.sp
                                    )
                                    if (tatil.aciklama.isNotEmpty()) {
                                        Text(
                                            text = tatil.aciklama,
                                            color = Color(0xFFB45309),
                                            fontSize = 12.sp
                                        )
                                    }
                                }
                                TextButton(onClick = {
                                    tatiller = tatiller.filterNot { it.id == tatil.id }
                                    tatilleriKaydet(context, tatiller)
                                }) {
                                    Text("Sil", color = Color(0xFF92400E), fontSize = 12.sp)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (cakismaMesaji != null && bekleyenKayit != null) {
        AlertDialog(
            onDismissRequest = {
                cakismaMesaji = null
                bekleyenKayit = null
            },
            title = { Text("Saat Çakışması Uyarısı", fontWeight = FontWeight.Bold) },
            text = { Text(cakismaMesaji ?: "") },
            confirmButton = {
                TextButton(
                    onClick = {
                        bekleyenKayit?.let {
                            kayitEkle(it)
                            seciliGun = it.gun
                        }
                        notGirdisi = ""
                        cakismaMesaji = null
                        bekleyenKayit = null
                        seciliSekme = 0
                    }
                ) {
                    Text("Yine de Ekle")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        cakismaMesaji = null
                        bekleyenKayit = null
                    }
                ) {
                    Text("Saati Düzenle")
                }
            }
        )
    }
}

@Composable
private fun SekmeButonu(
    baslik: String,
    secili: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Button(
        onClick = onClick,
        modifier = modifier,
        shape = RoundedCornerShape(12.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = if (secili) Color(0xFF2563EB) else Color.White,
            contentColor = if (secili) Color.White else Color(0xFF334155)
        )
    ) {
        Text(text = baslik, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
    }
}

@Composable
private fun DersKaydiKarti(
    item: DersKaydi,
    onToggle: () -> Unit,
    onDelete: () -> Unit
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = Color.White),
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Checkbox(
                        checked = item.tamamlandi,
                        onCheckedChange = { onToggle() }
                    )
                    Column {
                        Text(
                            text = item.ders,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = if (item.tamamlandi) Color(0xFF94A3B8) else Color(0xFF0F172A),
                            textDecoration = if (item.tamamlandi) TextDecoration.LineThrough else TextDecoration.None
                        )
                        Text(
                            text = item.tur,
                            fontSize = 12.sp,
                            color = Color(0xFF0D9488),
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
                if (item.saat.isNotEmpty()) {
                    Surface(
                        color = Color(0xFFDBEAFE),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Text(
                            text = item.saat,
                            color = Color(0xFF1E3A8A),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }
            }
            if (item.notMetni.isNotEmpty()) {
                Text(
                    text = item.notMetni,
                    fontSize = 13.sp,
                    color = Color(0xFF475569),
                    modifier = Modifier.padding(start = 12.dp, top = 6.dp)
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End
            ) {
                TextButton(onClick = onDelete) {
                    Text("Sil", color = Color(0xFFDC2626), fontSize = 12.sp)
                }
            }
        }
    }
}

private fun saatDakika(saat: String): Int {
    val parts = saat.trim().split(":")
    if (parts.size != 2) return 9999
    val h = parts[0].toIntOrNull() ?: return 9999
    val m = parts[1].toIntOrNull() ?: return 9999
    return h * 60 + m
}

private fun saatlerCakisiyor(saat1: String, saat2: String): Boolean {
    val d1 = saatDakika(saat1)
    val d2 = saatDakika(saat2)
    if (d1 == 9999 || d2 == 9999) return saat1.trim() == saat2.trim()
    return kotlin.math.abs(d1 - d2) < 40
}

private fun kayitlariYukle(context: Context): List<DersKaydi> {
    val prefs = context.getSharedPreferences(CANKI_PREFS, Context.MODE_PRIVATE)
    val raw = prefs.getString(KEY_KAYITLAR, "[]") ?: "[]"
    val liste = mutableListOf<DersKaydi>()
    return try {
        val arr = JSONArray(raw)
        for (i in 0 until arr.length()) {
            val obj = arr.getJSONObject(i)
            liste.add(
                DersKaydi(
                    id = obj.optString("id"),
                    gun = obj.optString("gun"),
                    saat = obj.optString("saat"),
                    ders = obj.optString("ders"),
                    tur = obj.optString("tur"),
                    notMetni = obj.optString("notMetni"),
                    tamamlandi = obj.optBoolean("tamamlandi", false)
                )
            )
        }
        liste
    } catch (_: Exception) {
        emptyList()
    }
}

private fun kayitlariKaydet(context: Context, kayitlar: List<DersKaydi>) {
    val arr = JSONArray()
    kayitlar.forEach { k ->
        val obj = JSONObject()
        obj.put("id", k.id)
        obj.put("gun", k.gun)
        obj.put("saat", k.saat)
        obj.put("ders", k.ders)
        obj.put("tur", k.tur)
        obj.put("notMetni", k.notMetni)
        obj.put("tamamlandi", k.tamamlandi)
        arr.put(obj)
    }
    context.getSharedPreferences(CANKI_PREFS, Context.MODE_PRIVATE)
        .edit()
        .putString(KEY_KAYITLAR, arr.toString())
        .apply()
}

private fun tatilleriYukle(context: Context): List<TatilGunu> {
    val prefs = context.getSharedPreferences(CANKI_PREFS, Context.MODE_PRIVATE)
    val raw = prefs.getString(KEY_TATILLER, "[]") ?: "[]"
    val liste = mutableListOf<TatilGunu>()
    return try {
        val arr = JSONArray(raw)
        for (i in 0 until arr.length()) {
            val obj = arr.getJSONObject(i)
            liste.add(
                TatilGunu(
                    id = obj.optString("id"),
                    gun = obj.optString("gun"),
                    tur = obj.optString("tur"),
                    aciklama = obj.optString("aciklama")
                )
            )
        }
        liste
    } catch (_: Exception) {
        emptyList()
    }
}

private fun tatilleriKaydet(context: Context, tatiller: List<TatilGunu>) {
    val arr = JSONArray()
    tatiller.forEach { t ->
        val obj = JSONObject()
        obj.put("id", t.id)
        obj.put("gun", t.gun)
        obj.put("tur", t.tur)
        obj.put("aciklama", t.aciklama)
        arr.put(obj)
    }
    context.getSharedPreferences(CANKI_PREFS, Context.MODE_PRIVATE)
        .edit()
        .putString(KEY_TATILLER, arr.toString())
        .apply()
}
