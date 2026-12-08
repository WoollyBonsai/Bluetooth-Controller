package com.example.bluetoothtrackpad

import android.content.Intent
import android.os.Bundle
import android.widget.Button
import android.widget.LinearLayout
import android.widget.SeekBar
import android.widget.Switch
import android.widget.TextView
import android.widget.ArrayAdapter
import android.widget.Spinner
import android.widget.AdapterView
import android.view.View
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat

class SettingsActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_settings)
        
        val switchDarkMode = findViewById<Switch>(R.id.switchDarkMode)
        val switchGyro = findViewById<Switch>(R.id.switchGyro)
        val seekSensitivity = findViewById<SeekBar>(R.id.seekSensitivity)
        val spinnerBtnPos = findViewById<Spinner>(R.id.spinnerTrackpadBtnPos)

        switchDarkMode.isChecked = SettingsManager.isDarkMode(this)
        switchDarkMode.setOnCheckedChangeListener { _, isChecked ->
            SettingsManager.setDarkMode(this, isChecked)
            SettingsManager.applyTheme(this)
        }

        switchGyro.isChecked = SettingsManager.isGyroEnabled(this, -1) // -1 for default layouts
        seekSensitivity.progress = SettingsManager.getSensitivity(this, -1)

        val btnPosOptions = arrayOf("Top", "Bottom")
        val adapter = ArrayAdapter(this, android.R.layout.simple_spinner_item, btnPosOptions)
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
        spinnerBtnPos.adapter = adapter
        spinnerBtnPos.setSelection(btnPosOptions.indexOf(SettingsManager.getTrackpadButtonPosition(this)))

        spinnerBtnPos.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(parent: AdapterView<*>?, view: View?, position: Int, id: Long) {
                SettingsManager.setTrackpadButtonPosition(this@SettingsActivity, btnPosOptions[position])
            }
            override fun onNothingSelected(parent: AdapterView<*>?) {}
        }

        switchGyro.setOnCheckedChangeListener { _, isChecked -> SettingsManager.setGyroEnabled(this, -1, isChecked) }
        seekSensitivity.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(seekBar: SeekBar?, progress: Int, fromUser: Boolean) {
                SettingsManager.setSensitivity(this@SettingsActivity, -1, progress)
            }
            override fun onStartTrackingTouch(seekBar: SeekBar?) {}
            override fun onStopTrackingTouch(seekBar: SeekBar?) {}
        })

        findViewById<Button>(R.id.btnCreateLayout).setOnClickListener {
            val intent = Intent(this, LayoutEditorActivity::class.java)
            // Using Intent Extra to create new vs edit
            startActivity(intent)
        }
    }

    override fun onResume() {
        super.onResume()
        refreshLayoutsList()
    }

    private fun refreshLayoutsList() {
        val container = findViewById<LinearLayout>(R.id.containerLayouts)
        container.removeAllViews()

        val layouts = LayoutManager.getLayouts(this)
        for (layout in layouts) {
            val row = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                setBackgroundResource(R.drawable.bg_card)
                elevation = 8f
                setPadding(28, 20, 20, 20)
                gravity = android.view.Gravity.CENTER_VERTICAL
                layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply {
                    setMargins(0, 0, 0, 18)
                }
            }

            val tvName = TextView(this).apply {
                text = "${layout.name} (${layout.widgets.size})"
                setTextColor(ContextCompat.getColor(this@SettingsActivity, R.color.text_primary))
                textSize = 15f
                layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
            }

            val btnEdit = Button(this).apply {
                text = "Edit"
                setBackgroundResource(R.drawable.bg_btn_secondary)
                setTextColor(ContextCompat.getColor(this@SettingsActivity, R.color.text_primary))
                elevation = 4f
                setOnClickListener {
                    val intent = Intent(this@SettingsActivity, LayoutEditorActivity::class.java)
                    intent.putExtra("layout_id", layout.id)
                    startActivity(intent)
                }
            }
            
            val btnDel = Button(this).apply {
                text = "Del"
                setBackgroundResource(R.drawable.bg_btn_secondary)
                setTextColor(ContextCompat.getColor(this@SettingsActivity, R.color.accent_red))
                elevation = 4f
                layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply {
                    setMargins(12, 0, 0, 0)
                }
                setOnClickListener {
                    val list = LayoutManager.getLayouts(this@SettingsActivity).filter { it.id != layout.id }
                    LayoutManager.saveLayouts(this@SettingsActivity, list)
                    refreshLayoutsList()
                }
            }

            row.addView(tvName)
            row.addView(btnEdit)
            row.addView(btnDel)
            container.addView(row)
        }
    }
}
