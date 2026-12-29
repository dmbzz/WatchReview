package com.watchreview.app.ui

import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.util.TypedValue
import android.view.LayoutInflater
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
import android.view.animation.AccelerateInterpolator
import android.view.animation.OvershootInterpolator
import android.view.inputmethod.EditorInfo
import android.view.inputmethod.InputMethodManager
import android.widget.EditText
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.core.widget.NestedScrollView
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import androidx.viewpager2.widget.ViewPager2
import com.watchreview.app.R
import com.watchreview.app.data.DiagramCache
import com.watchreview.app.data.Question
import com.watchreview.app.data.QuestionRepository
import com.watchreview.app.data.SubjectBank

class MainActivity : AppCompatActivity() {

    private enum class Screen {
        SUBJECTS, CATEGORIES, QUESTION_LIST, QUESTION_DETAIL, DIAGRAM_VIEWER
    }

    private var currentScreen: Screen = Screen.SUBJECTS

    // 5 pre-inflated screen layers (zero Activity/Window IPC overhead!)
    private lateinit var layerSubjects: View
    private lateinit var layerCategories: View
    private lateinit var layerQuestionList: View
    private lateinit var layerQuestionDetail: View
    private lateinit var layerDiagramViewer: View

    // Categories layer
    private lateinit var catScrollView: ScrollView
    private lateinit var catTitle: TextView
    private lateinit var catQuickSearchLabel: TextView
    private lateinit var catContainer: LinearLayout
    private lateinit var catCrownScroller: HeyTapCrownScroller

    // Question list layer
    private lateinit var listHeaderTitle: TextView
    private lateinit var searchPanel: LinearLayout
    private lateinit var etSearch: EditText
    private lateinit var btnClearSearch: TextView
    private lateinit var tvMatchCount: TextView
    private lateinit var tvEmpty: TextView
    private lateinit var rvQuestions: RecyclerView
    private lateinit var listLayoutManager: LinearLayoutManager
    private lateinit var listAdapter: QuestionListAdapter
    private lateinit var listCrownScroller: HeyTapCrownScroller

    private var isSearchHidden: Boolean = false
    private var isSearchPanelAnimating: Boolean = false
    private var panelTravelPx: Float = 0f

    // Question detail layer
    private lateinit var viewPager: ViewPager2
    private lateinit var tvProgress: TextView
    private lateinit var detailAdapter: QuestionPagerAdapter
    private lateinit var detailCrownScroller: HeyTapCrownScroller

    // Diagram viewer layer
    private lateinit var zoomImageView: ZoomImageView
    private var activeDiagramAsset: String? = null

    // Shared state
    private var activeSubjectId: String = "ee"
    private var activeCategoryId: String? = null
    private var currentList: List<Question> = emptyList()
    private var detailQuestions: List<Question> = emptyList()
    private var fontLevel: Int = 1

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        fontLevel = Prefs.getFontLevel(this)

        layerSubjects = findViewById(R.id.layerSubjects)
        layerCategories = findViewById(R.id.layerCategories)
        layerQuestionList = findViewById(R.id.layerQuestionList)
        layerQuestionDetail = findViewById(R.id.layerQuestionDetail)
        layerDiagramViewer = findViewById(R.id.layerDiagramViewer)

        setupSubjectsLayer()
        setupCategoriesLayer()
        setupQuestionListLayer()
        setupQuestionDetailLayer()
        setupDiagramViewerLayer()

        showScreen(Screen.SUBJECTS)
    }

    private fun showScreen(screen: Screen) {
        currentScreen = screen
        layerSubjects.visibility = if (screen == Screen.SUBJECTS) View.VISIBLE else View.GONE
        layerCategories.visibility = if (screen == Screen.CATEGORIES) View.VISIBLE else View.GONE
        layerQuestionList.visibility = if (screen == Screen.QUESTION_LIST) View.VISIBLE else View.GONE
        layerQuestionDetail.visibility = if (screen == Screen.QUESTION_DETAIL) View.VISIBLE else View.GONE
        layerDiagramViewer.visibility = if (screen == Screen.DIAGRAM_VIEWER) View.VISIBLE else View.GONE
    }

    private fun goBack(): Boolean {
        return when (currentScreen) {
            Screen.DIAGRAM_VIEWER -> {
                activeDiagramAsset = null
                zoomImageView.setImageDrawable(null)
                showScreen(Screen.QUESTION_DETAIL)
                true
            }
            Screen.QUESTION_DETAIL -> {
                detailCrownScroller.reset()
                showScreen(Screen.QUESTION_LIST)
                true
            }
            Screen.QUESTION_LIST -> {
                hideKeyboard()
                listCrownScroller.reset()
                showScreen(Screen.CATEGORIES)
                true
            }
            Screen.CATEGORIES -> {
                catCrownScroller.reset()
                showScreen(Screen.SUBJECTS)
                true
            }
            Screen.SUBJECTS -> false
        }
    }

    @Deprecated("Deprecated in Java")
    override fun onBackPressed() {
        if (!goBack()) {
            super.onBackPressed()
        }
    }

    override fun dispatchGenericMotionEvent(ev: MotionEvent?): Boolean {
        val handled = when (currentScreen) {
            Screen.QUESTION_DETAIL -> detailCrownScroller.onGenericMotionEvent(ev)
            Screen.QUESTION_LIST -> listCrownScroller.onGenericMotionEvent(ev)
            Screen.CATEGORIES -> catCrownScroller.onGenericMotionEvent(ev)
            else -> false
        }
        return if (handled) true else super.dispatchGenericMotionEvent(ev)
    }

    override fun onDestroy() {
        catCrownScroller.reset()
        listCrownScroller.reset()
        detailCrownScroller.reset()
        super.onDestroy()
    }

    // ==================== 1. SUBJECTS LAYER ====================
    private fun setupSubjectsLayer() {
        val subjects = QuestionRepository.ensureLoaded(this)
        val rvSubjects = layerSubjects.findViewById<RecyclerView>(R.id.rvSubjects)
        rvSubjects.layoutManager = LinearLayoutManager(this)
        rvSubjects.setHasFixedSize(true)
        rvSubjects.adapter = SubjectAdapter(subjects) { bank ->
            openCategories(bank)
        }
    }

    // ==================== 2. CATEGORIES LAYER ====================
    private fun setupCategoriesLayer() {
        catScrollView = layerCategories.findViewById(R.id.scrollCategories)
        catTitle = layerCategories.findViewById(R.id.tvSubjectTitle)
        catQuickSearchLabel = layerCategories.findViewById(R.id.tvQuickSearchLabel)
        catContainer = layerCategories.findViewById(R.id.containerCategoryCards)

        layerCategories.findViewById<View>(R.id.topBar).setOnClickListener { goBack() }
        layerCategories.findViewById<View>(R.id.btnQuickSearchAll).setOnClickListener {
            openQuestionList(activeSubjectId, null, "全库搜题", autoFocus = true)
        }

        catCrownScroller = HeyTapCrownScroller(
            context = this,
            hostView = catScrollView,
            onScrollBy = { dy -> catScrollView.scrollBy(0, dy) },
            onFling = { vy -> catScrollView.fling(vy) },
            onStopScroll = { catScrollView.smoothScrollBy(0, 0) }
        )
    }

    private fun openCategories(bank: SubjectBank) {
        activeSubjectId = bank.subjectId
        catTitle.text = bank.subjectName
        catQuickSearchLabel.text = "快捷搜全部 (${bank.questions.size})"
        catContainer.removeAllViews()

        val inflater = LayoutInflater.from(this)
        val dotColors = mapOf(
            "choice" to R.color.accent_blue,
            "multi_choice" to R.color.accent_cyan,
            "fill" to R.color.accent_green,
            "judge" to R.color.accent_amber,
            "short" to R.color.accent_purple,
            "calc" to R.color.accent_green,
            "analysis" to R.color.accent_red
        )
        for (cat in bank.categories) {
            val card = inflater.inflate(R.layout.item_category, catContainer, false)
            val dot = card.findViewById<View>(R.id.dotColor)
            val colorRes = dotColors[cat.id] ?: R.color.accent_cyan
            dot.background = GradientDrawable().apply {
                shape = GradientDrawable.OVAL
                setColor(ContextCompat.getColor(this@MainActivity, colorRes))
            }
            card.findViewById<TextView>(R.id.tvCategoryName).text = cat.name
            card.findViewById<TextView>(R.id.tvCategoryCount).text = "${cat.count} 题"
            card.setOnClickListener {
                openQuestionList(bank.subjectId, cat.id, cat.name, autoFocus = false)
            }
            catContainer.addView(card)
        }
        catScrollView.scrollTo(0, 0)
        showScreen(Screen.CATEGORIES)
    }

    // ==================== 3. QUESTION LIST LAYER ====================
    private fun setupQuestionListLayer() {
        layerQuestionList.findViewById<View>(R.id.topBar).setOnClickListener { goBack() }
        listHeaderTitle = layerQuestionList.findViewById(R.id.tvHeaderTitle)
        searchPanel = layerQuestionList.findViewById(R.id.searchPanel)
        etSearch = layerQuestionList.findViewById(R.id.etSearch)
        btnClearSearch = layerQuestionList.findViewById(R.id.btnClearSearch)
        tvMatchCount = layerQuestionList.findViewById(R.id.tvMatchCount)
        tvEmpty = layerQuestionList.findViewById(R.id.tvEmpty)
        rvQuestions = layerQuestionList.findViewById(R.id.rvQuestions)

        panelTravelPx = dp(60f)
        searchPanel.post {
            val measured = searchPanel.height + dp(12f)
            if (measured > dp(52f)) {
                panelTravelPx = measured
            }
        }

        listLayoutManager = LinearLayoutManager(this)
        rvQuestions.layoutManager = listLayoutManager
        rvQuestions.setHasFixedSize(true)
        rvQuestions.setItemViewCacheSize(12)
        listAdapter = QuestionListAdapter(showTypeTag = false) { position ->
            openQuestionDetail(position)
        }
        rvQuestions.adapter = listAdapter

        listCrownScroller = HeyTapCrownScroller(
            context = this,
            hostView = rvQuestions,
            onScrollBy = { dy -> rvQuestions.scrollBy(0, dy) },
            onFling = { vy -> rvQuestions.fling(0, vy) },
            onStopScroll = { rvQuestions.stopScroll() }
        )

        setupCollapsibleSearchScroll()

        etSearch.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}
            override fun afterTextChanged(s: Editable?) {
                if (currentScreen != Screen.QUESTION_LIST) return
                val q = s?.toString() ?: ""
                btnClearSearch.visibility = if (q.isNotEmpty()) View.VISIBLE else View.GONE
                if (q.isNotEmpty()) {
                    showSearchPanel(animated = true)
                }
                applyFilter(q)
            }
        })

        etSearch.setOnFocusChangeListener { _, hasFocus ->
            if (hasFocus && currentScreen == Screen.QUESTION_LIST) {
                showSearchPanel(animated = true)
            }
        }

        etSearch.setOnEditorActionListener { _, actionId, _ ->
            if (actionId == EditorInfo.IME_ACTION_SEARCH || actionId == EditorInfo.IME_ACTION_DONE) {
                hideKeyboard()
                true
            } else {
                false
            }
        }

        btnClearSearch.setOnClickListener {
            etSearch.setText("")
        }
    }

    private fun openQuestionList(subjectId: String, categoryId: String?, categoryName: String, autoFocus: Boolean) {
        activeSubjectId = subjectId
        activeCategoryId = categoryId
        val total = QuestionRepository.getQuestions(this, subjectId, categoryId).size
        listHeaderTitle.text = "$categoryName ($total)"
        listAdapter.showTypeTag = (categoryId == null)

        etSearch.setText("")
        etSearch.clearFocus()
        btnClearSearch.visibility = View.GONE
        showSearchPanel(animated = false)
        applyFilter("")
        showScreen(Screen.QUESTION_LIST)

        if (autoFocus) {
            etSearch.requestFocus()
            etSearch.postDelayed({
                if (currentScreen == Screen.QUESTION_LIST) {
                    val imm = getSystemService(INPUT_METHOD_SERVICE) as InputMethodManager
                    imm.showSoftInput(etSearch, InputMethodManager.SHOW_IMPLICIT)
                }
            }, 140)
        }
    }

    /**
     * Exact O(1) scrolled offset from position 0 — zero RecyclerView estimation jitter.
     */
    private fun exactTopScrolledPx(): Int {
        val firstPos = listLayoutManager.findFirstVisibleItemPosition()
        if (firstPos == RecyclerView.NO_POSITION) return 0
        if (firstPos > 0) return Int.MAX_VALUE
        val topView = listLayoutManager.findViewByPosition(0) ?: return 0
        return (rvQuestions.paddingTop - topView.top).coerceAtLeast(0)
    }

    private fun setupCollapsibleSearchScroll() {
        rvQuestions.addOnScrollListener(object : RecyclerView.OnScrollListener() {
            override fun onScrolled(recyclerView: RecyclerView, dx: Int, dy: Int) {
                if (etSearch.text.isNotEmpty() || etSearch.hasFocus()) {
                    if (isSearchHidden || searchPanel.translationY < 0f) {
                        showSearchPanel(animated = false)
                    }
                    return
                }
                val scrolledPx = exactTopScrolledPx()
                if (scrolledPx <= 4) {
                    if (isSearchHidden || searchPanel.translationY < 0f) {
                        showSearchPanel(animated = true)
                    }
                    return
                }
                if (dy > 0 && !isSearchHidden) {
                    if (isSearchPanelAnimating) {
                        searchPanel.animate().cancel()
                        isSearchPanelAnimating = false
                    }
                    val ty = (-scrolledPx.toFloat()).coerceIn(-panelTravelPx, 0f)
                    if (searchPanel.visibility != View.VISIBLE) {
                        searchPanel.visibility = View.VISIBLE
                    }
                    searchPanel.translationY = ty
                    searchPanel.alpha = (1f + ty / panelTravelPx).coerceIn(0f, 1f)
                    if (ty <= -panelTravelPx + 1f) {
                        isSearchHidden = true
                        searchPanel.visibility = View.INVISIBLE
                    }
                }
            }

            override fun onScrollStateChanged(recyclerView: RecyclerView, newState: Int) {
                if (newState != RecyclerView.SCROLL_STATE_IDLE) return
                if (etSearch.text.isNotEmpty() || etSearch.hasFocus()) return
                val scrolledPx = exactTopScrolledPx()
                if (scrolledPx <= 4) {
                    if (isSearchHidden || searchPanel.translationY < 0f) {
                        showSearchPanel(animated = true)
                    }
                } else if (scrolledPx > panelTravelPx * 0.45f && !isSearchHidden) {
                    hideSearchPanel(animated = true)
                }
            }
        })
    }

    private fun showSearchPanel(animated: Boolean) {
        if (isSearchPanelAnimating) {
            searchPanel.animate().cancel()
            isSearchPanelAnimating = false
        }
        isSearchHidden = false
        searchPanel.visibility = View.VISIBLE
        if (animated) {
            isSearchPanelAnimating = true
            searchPanel.animate()
                .translationY(0f)
                .alpha(1f)
                .setDuration(240L)
                .setInterpolator(OvershootInterpolator(0.75f))
                .withLayer()
                .withEndAction { isSearchPanelAnimating = false }
                .start()
        } else {
            searchPanel.translationY = 0f
            searchPanel.alpha = 1f
        }
    }

    private fun hideSearchPanel(animated: Boolean) {
        if (isSearchPanelAnimating) {
            searchPanel.animate().cancel()
            isSearchPanelAnimating = false
        }
        isSearchHidden = true
        if (animated) {
            isSearchPanelAnimating = true
            searchPanel.animate()
                .translationY(-panelTravelPx)
                .alpha(0f)
                .setDuration(180L)
                .setInterpolator(AccelerateInterpolator())
                .withLayer()
                .withEndAction {
                    isSearchPanelAnimating = false
                    if (isSearchHidden) searchPanel.visibility = View.INVISIBLE
                }
                .start()
        } else {
            searchPanel.translationY = -panelTravelPx
            searchPanel.alpha = 0f
            searchPanel.visibility = View.INVISIBLE
        }
    }

    private fun applyFilter(query: String) {
        currentList = QuestionRepository.searchQuestions(this, activeSubjectId, activeCategoryId, query)
        listAdapter.submit(currentList, query)
        rvQuestions.scrollToPosition(0)
        if (query.isBlank()) {
            tvMatchCount.text = "共 ${currentList.size} 题 · 左右滑换题"
        } else {
            tvMatchCount.text = "匹配到 ${currentList.size} 题"
            showSearchPanel(animated = false)
        }
        tvEmpty.visibility = if (currentList.isEmpty()) View.VISIBLE else View.GONE
    }

    // ==================== 4. QUESTION DETAIL LAYER ====================
    private fun setupQuestionDetailLayer() {
        viewPager = layerQuestionDetail.findViewById(R.id.viewPager)
        tvProgress = layerQuestionDetail.findViewById(R.id.tvProgress)

        // Entire top capsule returns immediately in <3ms
        layerQuestionDetail.findViewById<View>(R.id.topBar).setOnClickListener { goBack() }

        detailAdapter = QuestionPagerAdapter(
            fontLevel = fontLevel,
            onDiagramClick = { asset -> openDiagramViewer(asset) },
            onCycleFont = {
                fontLevel = Prefs.cycleFontLevel(this)
                detailAdapter.setFontLevel(fontLevel)
            }
        )
        viewPager.orientation = ViewPager2.ORIENTATION_HORIZONTAL
        viewPager.offscreenPageLimit = ViewPager2.OFFSCREEN_PAGE_LIMIT_DEFAULT
        viewPager.adapter = detailAdapter

        detailCrownScroller = HeyTapCrownScroller(
            context = this,
            hostView = viewPager,
            onScrollBy = { dy -> currentDetailScrollView()?.scrollBy(0, dy) },
            onFling = { vy -> currentDetailScrollView()?.fling(vy) },
            onStopScroll = { currentDetailScrollView()?.smoothScrollBy(0, 0) }
        )

        viewPager.registerOnPageChangeCallback(object : ViewPager2.OnPageChangeCallback() {
            override fun onPageSelected(position: Int) {
                detailCrownScroller.reset()
                updateDetailHeader(position)
                resetDetailPageScroll(position)
            }
        })
    }

    private fun openQuestionDetail(startIndex: Int) {
        if (currentList.isEmpty()) return
        hideKeyboard()
        val sameList = (detailQuestions === currentList)
        detailQuestions = currentList
        if (!sameList) {
            detailAdapter.submit(detailQuestions)
        }
        val clamped = startIndex.coerceIn(0, detailQuestions.size - 1)
        viewPager.setCurrentItem(clamped, false)
        updateDetailHeader(clamped)
        resetDetailPageScroll(clamped)
        showScreen(Screen.QUESTION_DETAIL)
    }

    private fun currentDetailScrollView(): NestedScrollView? {
        val rv = viewPager.getChildAt(0) as? RecyclerView ?: return null
        val vh = rv.findViewHolderForAdapterPosition(viewPager.currentItem)
        return vh?.itemView?.findViewById(R.id.scrollView)
    }

    private fun updateDetailHeader(position: Int) {
        if (position in detailQuestions.indices) {
            val q = detailQuestions[position]
            tvProgress.text = "${position + 1}/${detailQuestions.size} ${q.displayNumber}"
        }
    }

    private fun resetDetailPageScroll(position: Int) {
        val rv = viewPager.getChildAt(0) as? RecyclerView ?: return
        val vh = rv.findViewHolderForAdapterPosition(position)
        vh?.itemView?.findViewById<NestedScrollView>(R.id.scrollView)?.scrollTo(0, 0)
    }

    // ==================== 5. DIAGRAM VIEWER LAYER ====================
    private fun setupDiagramViewerLayer() {
        zoomImageView = layerDiagramViewer.findViewById(R.id.zoomImageView)
        layerDiagramViewer.findViewById<View>(R.id.btnClose).setOnClickListener { goBack() }
    }

    private fun openDiagramViewer(assetPath: String) {
        activeDiagramAsset = assetPath
        DiagramCache.getThumbnail(assetPath)?.let { zoomImageView.setImageBitmap(it) }
        showScreen(Screen.DIAGRAM_VIEWER)
        DiagramCache.loadFullResAsync(this, assetPath) { fullBmp ->
            if (currentScreen == Screen.DIAGRAM_VIEWER && activeDiagramAsset == assetPath) {
                zoomImageView.setImageBitmap(fullBmp)
            }
        }
    }

    private fun hideKeyboard() {
        val imm = getSystemService(INPUT_METHOD_SERVICE) as InputMethodManager
        imm.hideSoftInputFromWindow(etSearch.windowToken, 0)
    }

    private fun dp(value: Float): Float {
        return TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, value, resources.displayMetrics)
    }

    // ==================== ADAPTERS ====================
    private class SubjectAdapter(
        private val items: List<SubjectBank>,
        private val onClick: (SubjectBank) -> Unit
    ) : RecyclerView.Adapter<SubjectAdapter.VH>() {

        class VH(v: View) : RecyclerView.ViewHolder(v) {
            val tvBadge: TextView = v.findViewById(R.id.tvBadge)
            val tvName: TextView = v.findViewById(R.id.tvSubjectName)
            val tvMeta: TextView = v.findViewById(R.id.tvSubjectMeta)
        }

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VH {
            val v = LayoutInflater.from(parent.context).inflate(R.layout.item_subject, parent, false)
            return VH(v)
        }

        override fun getItemCount(): Int = items.size

        override fun onBindViewHolder(holder: VH, position: Int) {
            val item = items[position]
            holder.tvBadge.text = item.subjectName.take(1)
            holder.tvName.text = item.subjectName
            holder.tvMeta.text = "${item.questions.size} 题 · ${item.categories.size} 类题型"
            holder.itemView.setOnClickListener { onClick(item) }
        }
    }

    private class QuestionListAdapter(
        var showTypeTag: Boolean,
        private val onClick: (Int) -> Unit
    ) : RecyclerView.Adapter<QuestionListAdapter.VH>() {

        private var items: List<Question> = emptyList()
        private var queryTerms: List<String> = emptyList()

        fun submit(newItems: List<Question>, newQuery: String) {
            items = newItems
            queryTerms = RichMathFormatter.splitTerms(newQuery)
            notifyDataSetChanged()
        }

        class VH(v: View) : RecyclerView.ViewHolder(v) {
            val tvBadge: TextView = v.findViewById(R.id.tvIndexBadge)
            val tvTypeTag: TextView = v.findViewById(R.id.tvTypeTag)
            val tvHasDiagram: TextView = v.findViewById(R.id.tvHasDiagram)
            val tvAnswerTop: TextView = v.findViewById(R.id.tvAnswerTop)
            val tvPreview: TextView = v.findViewById(R.id.tvPreview)
        }

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VH {
            val v = LayoutInflater.from(parent.context).inflate(R.layout.item_question, parent, false)
            return VH(v)
        }

        override fun getItemCount(): Int = items.size

        override fun onBindViewHolder(holder: VH, position: Int) {
            val q = items[position]
            val ctx = holder.itemView.context
            holder.tvBadge.text = "${position + 1} · ${q.displayNumber}"
            if (showTypeTag) {
                holder.tvTypeTag.visibility = View.VISIBLE
                holder.tvTypeTag.text = q.categoryLabel()
            } else {
                holder.tvTypeTag.visibility = View.GONE
            }
            holder.tvHasDiagram.visibility = if (q.diagramAsset != null) View.VISIBLE else View.GONE

            if (!q.isSubjectiveCategory()) {
                holder.tvAnswerTop.visibility = View.VISIBLE
                val isJudgeFalse = q.category == "judge" && !q.isJudgeTrue()
                holder.tvAnswerTop.setTextColor(
                    ContextCompat.getColor(
                        ctx,
                        if (isJudgeFalse) R.color.accent_red else R.color.accent_green
                    )
                )
                holder.tvAnswerTop.text = RichMathFormatter.formatCached(
                    ctx,
                    "listans:${q.id}",
                    RichMathFormatter.buildListAnswerRaw(q),
                    convertPlainSubscripts = q.category != "judge"
                )
                holder.tvPreview.setTextColor(ContextCompat.getColor(ctx, R.color.text_secondary))
                holder.tvPreview.textSize = 11.5f
            } else {
                holder.tvAnswerTop.visibility = View.GONE
                holder.tvPreview.setTextColor(ContextCompat.getColor(ctx, R.color.text_primary))
                holder.tvPreview.textSize = 12.5f
            }

            val preview = q.plainPreview.ifBlank { q.displayNumber }
            val hlBg = ContextCompat.getColor(ctx, R.color.accent_amber_bg)
            val hlFg = ContextCompat.getColor(ctx, R.color.accent_amber)
            holder.tvPreview.text = RichMathFormatter.highlightWithTerms(
                ctx,
                "prev:${q.id}",
                preview,
                queryTerms,
                hlBg,
                hlFg
            )

            holder.itemView.setOnClickListener { onClick(position) }
        }
    }

    private class QuestionPagerAdapter(
        private var fontLevel: Int,
        private val onDiagramClick: (String) -> Unit,
        private val onCycleFont: () -> Unit
    ) : RecyclerView.Adapter<QuestionPagerAdapter.PageVH>() {

        companion object {
            private const val ORDER_UNSET = 0
            private const val ORDER_ANSWER_FIRST = 1
            private const val ORDER_QUESTION_FIRST = 2
        }

        private var items: List<Question> = emptyList()

        fun submit(newItems: List<Question>) {
            items = newItems
            notifyDataSetChanged()
        }

        fun setFontLevel(level: Int) {
            fontLevel = level
            notifyDataSetChanged()
        }

        class PageVH(v: View) : RecyclerView.ViewHolder(v) {
            val scrollView: NestedScrollView = v.findViewById(R.id.scrollView)
            val contentContainer: LinearLayout = v.findViewById(R.id.contentContainer)

            val cardAnswer: LinearLayout = v.findViewById(R.id.cardAnswer)
            val tvAnswerLabel: TextView = v.findViewById(R.id.tvAnswerLabel)
            val tvAnswerMain: TextView = v.findViewById(R.id.tvAnswerMain)
            val tvAnswerSub: TextView = v.findViewById(R.id.tvAnswerSub)

            val cardStem: LinearLayout = v.findViewById(R.id.cardStem)
            val tvStemTag: TextView = v.findViewById(R.id.tvStemTag)
            val tvStemBody: TextView = v.findViewById(R.id.tvStemBody)

            val cardDiagram: LinearLayout = v.findViewById(R.id.cardDiagram)
            val ivDiagram: ImageView = v.findViewById(R.id.ivDiagram)

            val optionsContainer: LinearLayout = v.findViewById(R.id.optionsContainer)
            val optRows: Array<LinearLayout> = arrayOf(
                v.findViewById(R.id.optRow0),
                v.findViewById(R.id.optRow1),
                v.findViewById(R.id.optRow2),
                v.findViewById(R.id.optRow3)
            )
            val optKeys: Array<TextView> = arrayOf(
                v.findViewById(R.id.optKey0),
                v.findViewById(R.id.optKey1),
                v.findViewById(R.id.optKey2),
                v.findViewById(R.id.optKey3)
            )
            val optVals: Array<TextView> = arrayOf(
                v.findViewById(R.id.optVal0),
                v.findViewById(R.id.optVal1),
                v.findViewById(R.id.optVal2),
                v.findViewById(R.id.optVal3)
            )

            val cardSteps: LinearLayout = v.findViewById(R.id.cardSteps)
            val tvStepsBody: TextView = v.findViewById(R.id.tvStepsBody)

            val footerBar: LinearLayout = v.findViewById(R.id.footerBar)
            val btnFontSizeBottom: TextView = v.findViewById(R.id.btnFontSizeBottom)

            var boundOrderMode: Int = ORDER_UNSET
            var boundDiagramAsset: String? = null
        }

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): PageVH {
            val v = LayoutInflater.from(parent.context).inflate(R.layout.item_question_page, parent, false)
            return PageVH(v)
        }

        override fun getItemCount(): Int = items.size

        override fun onBindViewHolder(holder: PageVH, position: Int) {
            holder.scrollView.scrollTo(0, 0)
            val ctx = holder.itemView.context
            val q = items[position]
            val bodySp = Prefs.bodySp(fontLevel)
            val ansSp = Prefs.answerHeroSp(fontLevel)
            val stepsSp = Prefs.stepsSp(fontLevel)

            val desiredOrder = if (q.isSubjectiveCategory()) ORDER_QUESTION_FIRST else ORDER_ANSWER_FIRST
            if (holder.boundOrderMode != desiredOrder) {
                holder.boundOrderMode = desiredOrder
                val c = holder.contentContainer
                c.removeAllViews()
                if (desiredOrder == ORDER_ANSWER_FIRST) {
                    c.addView(holder.cardAnswer)
                    c.addView(holder.cardStem)
                    c.addView(holder.cardDiagram)
                    c.addView(holder.optionsContainer)
                    c.addView(holder.cardSteps)
                } else {
                    c.addView(holder.cardStem)
                    c.addView(holder.cardDiagram)
                    c.addView(holder.cardAnswer)
                    c.addView(holder.cardSteps)
                    c.addView(holder.optionsContainer)
                }
                c.addView(holder.footerBar)
            }

            bindAnswerCard(ctx, holder, q, ansSp, bodySp, stepsSp)

            val stemPrefix = when (q.category) {
                "short" -> "题目 · 简答题"
                "calc" -> "题目 · 计算题"
                "analysis" -> "题目 · 综合分析"
                "multi_choice" -> "题目 · 多选题"
                else -> "题目"
            }
            holder.tvStemTag.text = buildString {
                append(stemPrefix)
                if (q.knowledgePoints.isNotEmpty()) {
                    append("  [")
                    append(q.knowledgePoints.take(2).joinToString(" · "))
                    append("]")
                }
            }
            holder.tvStemBody.setTextSize(TypedValue.COMPLEX_UNIT_SP, bodySp)
            holder.tvStemBody.text = RichMathFormatter.formatCached(
                ctx,
                "stem:${q.id}",
                q.stemHtml,
                convertPlainSubscripts = false
            )

            val diagAsset = q.diagramAsset
            if (diagAsset != null) {
                holder.cardDiagram.visibility = View.VISIBLE
                holder.boundDiagramAsset = diagAsset
                val cached = DiagramCache.getThumbnail(diagAsset)
                if (cached != null) {
                    holder.ivDiagram.setImageBitmap(cached)
                } else {
                    holder.ivDiagram.setImageDrawable(null)
                    DiagramCache.loadThumbnailAsync(ctx, diagAsset) { bmp ->
                        if (holder.boundDiagramAsset == diagAsset) {
                            holder.ivDiagram.setImageBitmap(bmp)
                        }
                    }
                }
                holder.cardDiagram.setOnClickListener { onDiagramClick(diagAsset) }
            } else {
                holder.boundDiagramAsset = null
                holder.cardDiagram.visibility = View.GONE
                holder.ivDiagram.setImageDrawable(null)
                holder.cardDiagram.setOnClickListener(null)
            }

            if (q.isChoiceCategory() && q.options.isNotEmpty()) {
                holder.optionsContainer.visibility = View.VISIBLE
                val correctKeys = q.correctOptionKeys()
                val green = ContextCompat.getColor(ctx, R.color.accent_green)
                val primary = ContextCompat.getColor(ctx, R.color.text_primary)
                val secondary = ContextCompat.getColor(ctx, R.color.text_secondary)
                val bgCorrect = ContextCompat.getDrawable(ctx, R.drawable.bg_option_correct)
                val bgNormal = ContextCompat.getDrawable(ctx, R.drawable.bg_option_normal)

                for (i in 0 until 4) {
                    if (i < q.options.size) {
                        val opt = q.options[i]
                        val isCorrect = opt.key.trim().uppercase() in correctKeys
                        holder.optRows[i].visibility = View.VISIBLE
                        holder.optRows[i].background = if (isCorrect) bgCorrect else bgNormal
                        holder.optKeys[i].text = "${opt.key}."
                        holder.optKeys[i].setTextColor(if (isCorrect) green else secondary)
                        holder.optKeys[i].setTextSize(TypedValue.COMPLEX_UNIT_SP, stepsSp)
                        holder.optVals[i].setTextColor(if (isCorrect) primary else secondary)
                        holder.optVals[i].setTextSize(TypedValue.COMPLEX_UNIT_SP, stepsSp)
                        holder.optVals[i].text = RichMathFormatter.formatCached(
                            ctx,
                            "opt:${q.id}:${opt.key}",
                            opt.html,
                            convertPlainSubscripts = true
                        )
                    } else {
                        holder.optRows[i].visibility = View.GONE
                    }
                }
            } else {
                holder.optionsContainer.visibility = View.GONE
            }

            // All subjective questions (short/calc/analysis) show their complete
            // step-by-step solving process directly inside cardAnswer.
            holder.cardSteps.visibility = View.GONE

            val label = Prefs.fontLevelLabel(fontLevel).removePrefix("字")
            holder.btnFontSizeBottom.text = "字号：$label"
            holder.btnFontSizeBottom.setOnClickListener { onCycleFont() }
        }

        private fun bindAnswerCard(
            ctx: android.content.Context,
            holder: PageVH,
            q: Question,
            ansSp: Float,
            bodySp: Float,
            stepsSp: Float
        ) {
            if (q.isSubjectiveCategory() && q.referenceSteps.isBlank() && q.referenceAnswer.isBlank()) {
                holder.cardAnswer.visibility = View.GONE
                return
            }
            holder.cardAnswer.visibility = View.VISIBLE

            val isJudgeFalse = q.category == "judge" && !q.isJudgeTrue()
            val accentColor = ContextCompat.getColor(
                ctx,
                if (isJudgeFalse) R.color.accent_red else R.color.accent_green
            )
            holder.cardAnswer.background = ContextCompat.getDrawable(
                ctx,
                if (isJudgeFalse) R.drawable.bg_answer_red else R.drawable.bg_answer_green
            )
            holder.tvAnswerLabel.setTextColor(accentColor)
            holder.tvAnswerLabel.text = when (q.category) {
                "choice" -> if (q.originalType == "single_choice") "标准答案 · 单选题" else "标准答案 · 选择题"
                "multi_choice" -> "标准答案 · 多选题"
                "fill" -> "标准答案 · 填空题"
                "judge" -> "标准答案 · 判断正误"
                "calc" -> "标准答案 · 计算题"
                "analysis" -> "标准答案 · 综合分析"
                "short" -> "标准答案 · 简答题"
                else -> "标准答案"
            }

            when (q.category) {
                "choice" -> {
                    holder.tvAnswerMain.setTextColor(accentColor)
                    holder.tvAnswerMain.setTextSize(TypedValue.COMPLEX_UNIT_SP, ansSp)
                    holder.tvAnswerMain.typeface = Typeface.DEFAULT_BOLD
                    holder.tvAnswerMain.text = "答案：${q.referenceAnswer.trim()}"

                    val optHtml = q.matchingOptionHtml()
                    if (!optHtml.isNullOrBlank()) {
                        holder.tvAnswerSub.visibility = View.VISIBLE
                        holder.tvAnswerSub.setTextSize(TypedValue.COMPLEX_UNIT_SP, (bodySp - 0.5f).coerceAtLeast(13f))
                        holder.tvAnswerSub.text = RichMathFormatter.formatCached(
                            ctx,
                            "choiceans:${q.id}",
                            optHtml,
                            convertPlainSubscripts = true
                        )
                    } else {
                        holder.tvAnswerSub.visibility = View.GONE
                    }
                }
                "multi_choice" -> {
                    holder.tvAnswerMain.setTextColor(accentColor)
                    holder.tvAnswerMain.setTextSize(TypedValue.COMPLEX_UNIT_SP, ansSp)
                    holder.tvAnswerMain.typeface = Typeface.DEFAULT_BOLD
                    holder.tvAnswerMain.text = "答案：${q.referenceAnswer.trim()}"

                    val subRaw = RichMathFormatter.buildMultiChoiceSubRaw(q)
                    if (subRaw.isNotBlank()) {
                        holder.tvAnswerSub.visibility = View.VISIBLE
                        holder.tvAnswerSub.setTextSize(TypedValue.COMPLEX_UNIT_SP, (bodySp - 0.5f).coerceAtLeast(13f))
                        holder.tvAnswerSub.text = RichMathFormatter.formatCached(
                            ctx,
                            "choiceans:${q.id}",
                            subRaw,
                            convertPlainSubscripts = true
                        )
                    } else {
                        holder.tvAnswerSub.visibility = View.GONE
                    }
                }
                "judge" -> {
                    val raw = if (q.isJudgeTrue()) "✓ 正确" else "✗ 错误"
                    holder.tvAnswerMain.setTextColor(accentColor)
                    holder.tvAnswerMain.setTextSize(TypedValue.COMPLEX_UNIT_SP, ansSp + 1f)
                    holder.tvAnswerMain.typeface = Typeface.DEFAULT_BOLD
                    holder.tvAnswerMain.text = RichMathFormatter.formatCached(
                        ctx,
                        "ans:${q.id}",
                        raw,
                        convertPlainSubscripts = false
                    )
                    holder.tvAnswerSub.visibility = View.GONE
                }
                "fill" -> {
                    holder.tvAnswerMain.setTextColor(ContextCompat.getColor(ctx, R.color.text_primary))
                    holder.tvAnswerMain.setTextSize(TypedValue.COMPLEX_UNIT_SP, (ansSp - 1.5f).coerceAtLeast(14.5f))
                    holder.tvAnswerMain.typeface = Typeface.DEFAULT_BOLD
                    holder.tvAnswerMain.text = RichMathFormatter.formatCached(
                        ctx,
                        "ans:${q.id}",
                        RichMathFormatter.formatFillAnswerText(q.referenceAnswer),
                        convertPlainSubscripts = true
                    )
                    holder.tvAnswerSub.visibility = View.GONE
                }
                else -> {
                    holder.tvAnswerMain.setTextColor(ContextCompat.getColor(ctx, R.color.text_primary))
                    holder.tvAnswerMain.setTextSize(TypedValue.COMPLEX_UNIT_SP, stepsSp)
                    holder.tvAnswerMain.typeface = Typeface.DEFAULT
                    holder.tvAnswerMain.text = RichMathFormatter.formatSubjectiveAnswerCached(ctx, q)
                    holder.tvAnswerSub.visibility = View.GONE
                }
            }
        }
    }
}
