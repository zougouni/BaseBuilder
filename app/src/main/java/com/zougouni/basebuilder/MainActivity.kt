package com.zougouni.basebuilder

import android.app.Activity
import android.app.AlertDialog
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.AdapterView
import android.widget.ArrayAdapter
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.Spinner
import android.widget.TextView
import android.widget.Toast
import com.zougouni.basebuilder.model.Explosive
import com.zougouni.basebuilder.model.PieceData
import com.zougouni.basebuilder.model.PieceKind
import com.zougouni.basebuilder.model.Tier
import com.zougouni.basebuilder.ui.Controller
import com.zougouni.basebuilder.ui.PlannerView
import com.zougouni.basebuilder.ui.Tool

class MainActivity : Activity() {

    private lateinit var controller: Controller
    private lateinit var glView: PlannerView
    private lateinit var textInfo: TextView
    private lateinit var textCost: TextView
    private lateinit var textUpkeep: TextView
    private lateinit var textRaid: TextView
    private lateinit var textPath: TextView
    private lateinit var textLevel: TextView
    private lateinit var paletteRow: LinearLayout
    private lateinit var btnView: Button
    private lateinit var btnSelect: Button
    private lateinit var btnPlace: Button
    private lateinit var btnDeleteTool: Button
    private var category = PieceKind.Category.STRUCTURE

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        controller = Controller(this)
        glView = findViewById(R.id.glView)
        glView.attach(controller)

        textInfo = findViewById(R.id.textInfo)
        textCost = findViewById(R.id.textCost)
        textUpkeep = findViewById(R.id.textUpkeep)
        textRaid = findViewById(R.id.textRaid)
        textPath = findViewById(R.id.textPath)
        textLevel = findViewById(R.id.textLevel)
        paletteRow = findViewById(R.id.paletteRow)
        btnView = findViewById(R.id.btnView)
        btnSelect = findViewById(R.id.btnSelect)
        btnPlace = findViewById(R.id.btnPlace)
        btnDeleteTool = findViewById(R.id.btnDeleteTool)

        setupSpinners()
        setupButtons()
        buildPalette()
        updateToolButtons()

        controller.onChange = { runOnUiThread { updatePanels() } }

        val prefs = prefs()
        val current = prefs.getString("current", null)
        if (current != null) controller.importJson(current)
        controller.refresh()
    }

    override fun onPause() {
        super.onPause()
        prefs().edit().putString("current", controller.exportJson()).apply()
    }

    private fun prefs() = getSharedPreferences("designs", Context.MODE_PRIVATE)

    private fun setupSpinners() {
        val spinnerTier: Spinner = findViewById(R.id.spinnerTier)
        val tierAdapter = ArrayAdapter(this, android.R.layout.simple_spinner_item, Tier.entries.map { it.label })
        tierAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
        spinnerTier.adapter = tierAdapter
        spinnerTier.setSelection(com.zougouni.basebuilder.model.Tier.WOOD.ordinal)
        spinnerTier.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(parent: AdapterView<*>?, v: View?, pos: Int, id: Long) {
                controller.tier = com.zougouni.basebuilder.model.Tier.entries[pos]
            }
            override fun onNothingSelected(parent: AdapterView<*>?) {}
        }

        val spinnerCat: Spinner = findViewById(R.id.spinnerCat)
        val catAdapter = ArrayAdapter(this, android.R.layout.simple_spinner_item, PieceKind.Category.entries.map { it.label })
        catAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
        spinnerCat.adapter = catAdapter
        spinnerCat.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(parent: AdapterView<*>?, v: View?, pos: Int, id: Long) {
                category = PieceKind.Category.entries[pos]
                buildPalette()
            }
            override fun onNothingSelected(parent: AdapterView<*>?) {}
        }

        val spinnerBoom: Spinner = findViewById(R.id.spinnerBoom)
        val boomAdapter = ArrayAdapter(this, android.R.layout.simple_spinner_item, Explosive.entries.map { it.label })
        boomAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
        spinnerBoom.adapter = boomAdapter
        spinnerBoom.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(parent: AdapterView<*>?, v: View?, pos: Int, id: Long) {
                controller.explosive = Explosive.entries[pos]
                controller.refresh()
            }
            override fun onNothingSelected(parent: AdapterView<*>?) {}
        }
    }

    private fun setupButtons() {
        findViewById<Button>(R.id.btnNew).setOnClickListener {
            AlertDialog.Builder(this)
                .setMessage(R.string.confirm_new)
                .setPositiveButton(R.string.yes) { _, _ -> controller.newDesign() }
                .setNegativeButton(R.string.no, null)
                .show()
        }
        findViewById<Button>(R.id.btnSave).setOnClickListener { showSaveDialog() }
        findViewById<Button>(R.id.btnLoad).setOnClickListener { showLoadDialog() }
        findViewById<Button>(R.id.btnShare).setOnClickListener { shareDesign() }
        findViewById<Button>(R.id.btnImport).setOnClickListener { showImportDialog() }
        findViewById<Button>(R.id.btnUndo).setOnClickListener { controller.undo() }
        findViewById<Button>(R.id.btnRedo).setOnClickListener { controller.redo() }

        btnSelect.setOnClickListener { setTool(Tool.SELECT) }
        btnPlace.setOnClickListener { setTool(Tool.PLACE) }
        btnDeleteTool.setOnClickListener { setTool(Tool.DELETE) }

        findViewById<Button>(R.id.btnRotate).setOnClickListener {
            controller.rotateGhost()
            controller.refresh()
        }
        findViewById<Button>(R.id.btnView).setOnClickListener {
            controller.camera.twoD = !controller.camera.twoD
            btnView.setText(if (controller.camera.twoD) R.string.view3d else R.string.view2d)
        }
        findViewById<Button>(R.id.btnTransp).setOnClickListener {
            controller.transparentMode = !controller.transparentMode
            glView.invalidateMesh()
        }
        findViewById<Button>(R.id.btnZoomIn).setOnClickListener { controller.camera.zoomBy(0.8f) }
        findViewById<Button>(R.id.btnZoomOut).setOnClickListener { controller.camera.zoomBy(1.25f) }
        findViewById<Button>(R.id.btnLevelUp).setOnClickListener { controller.changeLevel(controller.level + 1) }
        findViewById<Button>(R.id.btnLevelDown).setOnClickListener { controller.changeLevel(controller.level - 1) }
    }

    private fun setTool(t: Tool) {
        controller.tool = t
        if (t != Tool.PLACE) controller.clearGhost()
        controller.refresh()
        updateToolButtons()
        glView.invalidateMesh()
    }

    private fun updateToolButtons() {
        btnSelect.alpha = if (controller.tool == Tool.SELECT) 1f else 0.4f
        btnPlace.alpha = if (controller.tool == Tool.PLACE) 1f else 0.4f
        btnDeleteTool.alpha = if (controller.tool == Tool.DELETE) 1f else 0.4f
    }

    private fun buildPalette() {
        paletteRow.removeAllViews()
        PieceKind.entries.filter { it.category == category }.forEach { k ->
            val b = Button(this)
            b.text = k.label
            b.setTextSize(11f)
            b.setSingleLine(false)
            val minTouch = (48 * resources.displayMetrics.density).toInt()
            b.minimumWidth = minTouch
            b.minimumHeight = minTouch
            b.setPadding(12, 8, 12, 8)
            b.setOnClickListener {
                controller.kind = k
                // murs/planchers/escaliers se posent au moins à l'étage 1
                if ((k.isWall || k.isFloor || k.isStairs) && controller.level < 1) controller.level = 1
                setTool(Tool.PLACE)
                controller.refresh()
            }
            paletteRow.addView(b)
        }
    }

    private fun updatePanels() {
        val sel = controller.selected
        textInfo.text = if (sel != null) {
            getString(R.string.piece_info, sel.kind.label, sel.tier.label, PieceData.hpOf(sel))
        } else {
            getString(R.string.no_selection)
        }
        textCost.text = "${getString(R.string.cost_label)} : ${controller.buildCost.format()}"
        textUpkeep.text = "${getString(R.string.upkeep_label)} : ${controller.upkeep.format()}"
        textRaid.text = "${getString(R.string.raid_label)} (${controller.explosive.label}) : ${controller.raidTotal}"
        textPath.text = "${getString(R.string.tc_path_label)} : ${controller.raidPathCost}"
        textLevel.text = getString(R.string.level_active, controller.level)
        glView.invalidateMesh()
    }

    private fun showSaveDialog() {
        val input = EditText(this)
        AlertDialog.Builder(this)
            .setTitle(R.string.design_name)
            .setView(input)
            .setPositiveButton(R.string.ok) { _, _ ->
                val name = input.text.toString().trim()
                if (name.isNotEmpty()) {
                    val json = controller.exportJson()
                    prefs().edit()
                        .putString("design_$name", json)
                        .putString("current", json)
                        .apply()
                    Toast.makeText(this, R.string.saved, Toast.LENGTH_SHORT).show()
                }
            }
            .setNegativeButton(R.string.cancel, null)
            .show()
    }

    private fun showLoadDialog() {
        val names = prefs().all.keys
            .filter { it.startsWith("design_") }
            .map { it.removePrefix("design_") }
            .sorted()
        if (names.isEmpty()) {
            Toast.makeText(this, R.string.no_saved_designs, Toast.LENGTH_SHORT).show()
            return
        }
        AlertDialog.Builder(this)
            .setTitle(R.string.load)
            .setItems(names.toTypedArray()) { _, which ->
                val json = prefs().getString("design_${names[which]}", null)
                if (json != null && controller.importJson(json)) {
                    prefs().edit().putString("current", json).apply()
                    Toast.makeText(this, R.string.loaded, Toast.LENGTH_SHORT).show()
                }
            }
            .show()
    }

    private fun shareDesign() {
        val code = controller.exportCode()
        val clip = getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        clip.setPrimaryClip(ClipData.newPlainText("BaseBuilder", code))
        Toast.makeText(this, R.string.code_copied, Toast.LENGTH_SHORT).show()
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, code)
        }
        startActivity(Intent.createChooser(intent, getString(R.string.share)))
    }

    private fun showImportDialog() {
        val input = EditText(this)
        input.setHint(R.string.paste_code)
        AlertDialog.Builder(this)
            .setTitle(R.string.import_design)
            .setView(input)
            .setPositiveButton(R.string.ok) { _, _ ->
                val ok = controller.importCode(input.text.toString())
                Toast.makeText(this, if (ok) R.string.loaded else R.string.import_error, Toast.LENGTH_SHORT).show()
                if (ok) prefs().edit().putString("current", controller.exportJson()).apply()
            }
            .setNegativeButton(R.string.cancel, null)
            .show()
    }
}
