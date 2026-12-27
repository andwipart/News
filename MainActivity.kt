package com.example.ihsgnewsticker

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.text.Editable
import android.text.TextWatcher
import android.view.View
import android.widget.CheckBox
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.RadioButton
import android.widget.RadioGroup
import android.widget.SeekBar
import android.widget.TextView
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import com.google.android.material.button.MaterialButton
import com.google.android.material.switchmaterial.SwitchMaterial
import com.google.android.material.textfield.TextInputEditText

class MainActivity : AppCompatActivity() {

    private lateinit var prefs: TickerPreferences

    private lateinit var previewMarquee: MarqueeTextView
    private lateinit var tvStatus: TextView
    private lateinit var btnStart: MaterialButton
    private lateinit var btnStop: MaterialButton
    private lateinit var btnApply: MaterialButton

    private lateinit var rgPosition: RadioGroup
    private lateinit var rbTopCenter: RadioButton
    private lateinit var rbBottom: RadioButton
    private lateinit var rbEdgeRight: RadioButton
    private lateinit var rbEdgeLeft: RadioButton
    private lateinit var sbOffset: SeekBar
    private lateinit var tvOffsetLabel: TextView

    private lateinit var swIncludeIhsg: SwitchMaterial
    private lateinit var cbGoogleNews: CheckBox
    private lateinit var cbCnbc: CheckBox
    private lateinit var cbCnn: CheckBox
    private lateinit var cbDetikNews: CheckBox
    private lateinit var cbAntara: CheckBox
    private lateinit var cbTempo: CheckBox
    private lateinit var cbRepublika: CheckBox
    private lateinit var sbNewsPerSource: SeekBar
    private lateinit var tvNewsCountLabel: TextView
    private lateinit var etCustomRss: TextInputEditText

    private lateinit var sbBgAlpha: SeekBar
    private lateinit var tvOpacityLabel: TextView
    private lateinit var llBgSwatches: LinearLayout
    private lateinit var etBgHex: EditText

    private lateinit var llTextSwatches: LinearLayout
    private lateinit var etTextHex: EditText

    private lateinit var sbFontSize: SeekBar
    private lateinit var tvFontSizeLabel: TextView
    private lateinit var sbSpeed: SeekBar
    private lateinit var tvSpeedLabel: TextView

    private lateinit var swIntervalMode: SwitchMaterial
    private lateinit var sbShowDuration: SeekBar
    private lateinit var tvShowDurationLabel: TextView
    private lateinit var sbHideInterval: SeekBar
    private lateinit var tvHideIntervalLabel: TextView
    private lateinit var sbRefreshMinutes: SeekBar
    private lateinit var tvRefreshLabel: TextView

    private val notifPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { /* optional */ }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        prefs = TickerPreferences(this)
        bindViews()
        setupSwatches()
        loadToUi(prefs.load())
        setupListeners()
        updateStatusLabel()
        previewMarquee.setTickerText(
            "IHSG 7.250,45 (+0,62% ▲)   •   [TRENDING] Berita populer terbaru dari berbagai kanal   •   [CNBC] Update pasar & ekonomi terkini   •   "
        )
    }

    override fun onResume() {
        super.onResume()
        updateStatusLabel()
    }

    private fun bindViews() {
        previewMarquee = findViewById(R.id.previewMarquee)
        tvStatus = findViewById(R.id.tvStatus)
        btnStart = findViewById(R.id.btnStart)
        btnStop = findViewById(R.id.btnStop)
        btnApply = findViewById(R.id.btnApply)

        rgPosition = findViewById(R.id.rgPosition)
        rbTopCenter = findViewById(R.id.rbTopCenter)
        rbBottom = findViewById(R.id.rbBottom)
        rbEdgeRight = findViewById(R.id.rbEdgeRight)
        rbEdgeLeft = findViewById(R.id.rbEdgeLeft)
        sbOffset = findViewById(R.id.sbOffset)
        tvOffsetLabel = findViewById(R.id.tvOffsetLabel)

        swIncludeIhsg = findViewById(R.id.swIncludeIhsg)
        cbGoogleNews = findViewById(R.id.cbGoogleNews)
        cbCnbc = findViewById(R.id.cbCnbc)
        cbCnn = findViewById(R.id.cbCnn)
        cbDetikNews = findViewById(R.id.cbDetikNews)
        cbAntara = findViewById(R.id.cbAntara)
        cbTempo = findViewById(R.id.cbTempo)
        cbRepublika = findViewById(R.id.cbRepublika)
        sbNewsPerSource = findViewById(R.id.sbNewsPerSource)
        tvNewsCountLabel = findViewById(R.id.tvNewsCountLabel)
        etCustomRss = findViewById(R.id.etCustomRss)

        sbBgAlpha = findViewById(R.id.sbBgAlpha)
        tvOpacityLabel = findViewById(R.id.tvOpacityLabel)
        llBgSwatches = findViewById(R.id.llBgSwatches)
        etBgHex = findViewById(R.id.etBgHex)

        llTextSwatches = findViewById(R.id.llTextSwatches)
        etTextHex = findViewById(R.id.etTextHex)

        sbFontSize = findViewById(R.id.sbFontSize)
        tvFontSizeLabel = findViewById(R.id.tvFontSizeLabel)
        sbSpeed = findViewById(R.id.sbSpeed)
        tvSpeedLabel = findViewById(R.id.tvSpeedLabel)

        swIntervalMode = findViewById(R.id.swIntervalMode)
        sbShowDuration = findViewById(R.id.sbShowDuration)
        tvShowDurationLabel = findViewById(R.id.tvShowDurationLabel)
        sbHideInterval = findViewById(R.id.sbHideInterval)
        tvHideIntervalLabel = findViewById(R.id.tvHideIntervalLabel)
        sbRefreshMinutes = findViewById(R.id.sbRefreshMinutes)
        tvRefreshLabel = findViewById(R.id.tvRefreshLabel)
    }

    private fun setupSwatches() {
        val bgColors = listOf("#000000", "#0F172A", "#0F766E", "#1E3A8A", "#7F1D1D", "#FFFFFF")
        val textColors = listOf("#FFFFFF", "#FACC15", "#4ADE80", "#38BDF8", "#FB7185", "#000000")

        bgColors.forEach { hex ->
            llBgSwatches.addView(createSwatchView(hex) {
                etBgHex.setText(hex)
                updatePreview()
            })
        }
        textColors.forEach { hex ->
            llTextSwatches.addView(createSwatchView(hex) {
                etTextHex.setText(hex)
                updatePreview()
            })
        }
    }

    private fun createSwatchView(hex: String, onClick: () -> Unit): View {
        val size = (resources.displayMetrics.density * 30).toInt()
        val margin = (resources.displayMetrics.density * 8).toInt()
        return View(this).apply {
            layoutParams = LinearLayout.LayoutParams(size, size).apply {
                marginEnd = margin
            }
            background = GradientDrawable().apply {
                shape = GradientDrawable.OVAL
                setColor(Color.parseColor(hex))
                setStroke(3, Color.parseColor("#CBD5E1"))
            }
            setOnClickListener { onClick() }
        }
    }

    private fun loadToUi(cfg: TickerConfig) {
        when (cfg.position) {
            TickerPosition.TOP_CENTER -> rbTopCenter.isChecked = true
            TickerPosition.BOTTOM -> rbBottom.isChecked = true
            TickerPosition.EDGE_RIGHT -> rbEdgeRight.isChecked = true
            TickerPosition.EDGE_LEFT -> rbEdgeLeft.isChecked = true
        }
        sbOffset.progress = cfg.edgeOffsetDp.coerceIn(0, 120)
        tvOffsetLabel.text = "Jarak dari tepi (offset): ${sbOffset.progress} dp"

        swIncludeIhsg.isChecked = cfg.includeIhsg
        cbGoogleNews.isChecked = cfg.rssGoogleNews
        cbCnbc.isChecked = cfg.rssCnbc
        cbCnn.isChecked = cfg.rssCnn
        cbDetikNews.isChecked = cfg.rssDetikNews
        cbAntara.isChecked = cfg.rssAntara
        cbTempo.isChecked = cfg.rssTempo
        cbRepublika.isChecked = cfg.rssRepublika
        sbNewsPerSource.progress = (cfg.newsPerSource - 1).coerceIn(0, 9)
        tvNewsCountLabel.text = "Jumlah berita terbaru per kanal: ${cfg.newsPerSource}"
        etCustomRss.setText(cfg.customRssUrl)

        sbBgAlpha.progress = cfg.bgAlphaPercent.coerceIn(0, 100)
        tvOpacityLabel.text = "Transparansi Background Fill: ${sbBgAlpha.progress}%"
        etBgHex.setText(cfg.bgColorHex)
        etTextHex.setText(cfg.textColorHex)

        sbFontSize.progress = (cfg.fontSizeSp - 10).coerceIn(0, 16)
        tvFontSizeLabel.text = "Ukuran Teks: ${cfg.fontSizeSp} sp"

        sbSpeed.progress = (cfg.speedPxPerSec - 30).coerceIn(0, 220)
        tvSpeedLabel.text = "Kecepatan Jalan: ${cfg.speedPxPerSec} px/dtk"

        swIntervalMode.isChecked = cfg.intervalMode
        sbShowDuration.progress = (cfg.showDurationSec - 10).coerceIn(0, 110)
        tvShowDurationLabel.text = "Durasi Tampil: ${cfg.showDurationSec} detik"

        sbHideInterval.progress = (cfg.hideIntervalMin - 1).coerceIn(0, 59)
        tvHideIntervalLabel.text = "Jeda Sembunyi: ${cfg.hideIntervalMin} menit"

        sbRefreshMinutes.progress = (cfg.refreshIntervalMin - 1).coerceIn(0, 29)
        tvRefreshLabel.text = "Interval Refresh Berita & IHSG: ${cfg.refreshIntervalMin} menit"

        updatePreview()
    }

    private fun readFromUi(): TickerConfig {
        val pos = when (rgPosition.checkedRadioButtonId) {
            R.id.rbBottom -> TickerPosition.BOTTOM
            R.id.rbEdgeRight -> TickerPosition.EDGE_RIGHT
            R.id.rbEdgeLeft -> TickerPosition.EDGE_LEFT
            else -> TickerPosition.TOP_CENTER
        }
        return TickerConfig(
            position = pos,
            edgeOffsetDp = sbOffset.progress,
            includeIhsg = swIncludeIhsg.isChecked,
            rssGoogleNews = cbGoogleNews.isChecked,
            rssCnbc = cbCnbc.isChecked,
            rssCnn = cbCnn.isChecked,
            rssDetikNews = cbDetikNews.isChecked,
            rssAntara = cbAntara.isChecked,
            rssTempo = cbTempo.isChecked,
            rssRepublika = cbRepublika.isChecked,
            newsPerSource = sbNewsPerSource.progress + 1,
            customRssUrl = etCustomRss.text?.toString()?.trim() ?: "",
            bgColorHex = etBgHex.text?.toString()?.trim().orEmpty().ifEmpty { "#000000" },
            bgAlphaPercent = sbBgAlpha.progress,
            textColorHex = etTextHex.text?.toString()?.trim().orEmpty().ifEmpty { "#FFFFFF" },
            fontSizeSp = sbFontSize.progress + 10,
            speedPxPerSec = sbSpeed.progress + 30,
            intervalMode = swIntervalMode.isChecked,
            showDurationSec = sbShowDuration.progress + 10,
            hideIntervalMin = sbHideInterval.progress + 1,
            refreshIntervalMin = sbRefreshMinutes.progress + 1
        )
    }

    private fun updatePreview() {
        val cfg = readFromUi()
        previewMarquee.setBackgroundColor(cfg.resolvedBgColor())
        previewMarquee.setTextColorInt(cfg.resolvedTextColor())
        previewMarquee.setTextSizeSp(cfg.fontSizeSp)
        previewMarquee.setSpeedPxPerSec(cfg.speedPxPerSec)
    }

    private fun setupListeners() {
        val seekListener = object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(seekBar: SeekBar?, progress: Int, fromUser: Boolean) {
                when (seekBar?.id) {
                    R.id.sbOffset -> tvOffsetLabel.text = "Jarak dari tepi (offset): $progress dp"
                    R.id.sbNewsPerSource -> tvNewsCountLabel.text = "Jumlah berita terbaru per kanal: ${progress + 1}"
                    R.id.sbBgAlpha -> tvOpacityLabel.text = "Transparansi Background Fill: $progress%"
                    R.id.sbFontSize -> tvFontSizeLabel.text = "Ukuran Teks: ${progress + 10} sp"
                    R.id.sbSpeed -> tvSpeedLabel.text = "Kecepatan Jalan: ${progress + 30} px/dtk"
                    R.id.sbShowDuration -> tvShowDurationLabel.text = "Durasi Tampil: ${progress + 10} detik"
                    R.id.sbHideInterval -> tvHideIntervalLabel.text = "Jeda Sembunyi: ${progress + 1} menit"
                    R.id.sbRefreshMinutes -> tvRefreshLabel.text = "Interval Refresh Berita & IHSG: ${progress + 1} menit"
                }
                updatePreview()
            }

            override fun onStartTrackingTouch(seekBar: SeekBar?) {}
            override fun onStopTrackingTouch(seekBar: SeekBar?) {}
        }

        listOf(
            sbOffset, sbNewsPerSource, sbBgAlpha, sbFontSize, sbSpeed,
            sbShowDuration, sbHideInterval, sbRefreshMinutes
        ).forEach { it.setOnSeekBarChangeListener(seekListener) }

        val hexWatcher = object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                updatePreview()
            }
            override fun afterTextChanged(s: Editable?) {}
        }
        etBgHex.addTextChangedListener(hexWatcher)
        etTextHex.addTextChangedListener(hexWatcher)

        btnStart.setOnClickListener {
            prefs.save(readFromUi())
            if (ensurePermissions()) {
                startTickerService()
            }
        }

        btnStop.setOnClickListener {
            stopService(Intent(this, TickerOverlayService::class.java))
            tvStatus.text = "Status: Tidak aktif"
        }

        btnApply.setOnClickListener {
            prefs.save(readFromUi())
            Toast.makeText(this, "Pengaturan disimpan & data diperbarui", Toast.LENGTH_SHORT).show()
            if (TickerOverlayService.isRunning) {
                startTickerService()
            }
        }
    }

    private fun ensurePermissions(): Boolean {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS)
                != PackageManager.PERMISSION_GRANTED
            ) {
                notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }

        if (!Settings.canDrawOverlays(this)) {
            Toast.makeText(
                this,
                "Aktifkan izin 'Tampilkan di atas aplikasi lain' terlebih dahulu",
                Toast.LENGTH_LONG
            ).show()
            val intent = Intent(
                Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                Uri.parse("package:$packageName")
            )
            startActivity(intent)
            return false
        }
        return true
    }

    private fun startTickerService() {
        val intent = Intent(this, TickerOverlayService::class.java)
        ContextCompat.startForegroundService(this, intent)
        tvStatus.text = "Status: Aktif berjalan di layar"
    }

    private fun updateStatusLabel() {
        tvStatus.text = if (TickerOverlayService.isRunning) {
            "Status: Aktif berjalan di layar"
        } else {
            "Status: Tidak aktif"
        }
    }
}
