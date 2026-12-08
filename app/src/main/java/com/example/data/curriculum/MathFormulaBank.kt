package com.example.data.curriculum

data class MathFormulaItem(
    val id: String,
    val chapterId: String,
    val chapterTitle: String,
    val topic: String,
    val formula: String,
    val notes: String,
    val workedExample: String? = null
)

data class WorkedMathProblem(
    val id: String,
    val chapterId: String,
    val topicTag: String, // e.g. "Quadratic Equations", "Trigonometry", etc.
    val marks: Int,
    val difficulty: String, // "Foundation" | "Board Standard" | "HOTS"
    val question: String,
    val steps: List<String>,
    val finalAnswer: String,
    val label: String = "Original Practice Example"
)

data class TrigAngleRow(
    val ratio: String,
    val deg0: String,
    val deg30: String,
    val deg45: String,
    val deg60: String,
    val deg90: String
)

object MathFormulaBank {

    val focusTopics: List<String> = listOf(
        "All",
        "Quadratic Equations",
        "Pair of Linear Equations",
        "Arithmetic Progressions",
        "Triangles",
        "Trigonometry",
        "Statistics",
        "Probability",
        "Other Chapters"
    )

    val trigTable: List<TrigAngleRow> = listOf(
        TrigAngleRow("sin θ", "0", "1/2", "1/√2", "√3/2", "1"),
        TrigAngleRow("cos θ", "1", "√3/2", "1/√2", "1/2", "0"),
        TrigAngleRow("tan θ", "0", "1/√3", "1", "√3", "Not def."),
        TrigAngleRow("cosec θ", "Not def.", "2", "√2", "2/√3", "1"),
        TrigAngleRow("sec θ", "1", "2/√3", "√2", "2", "Not def."),
        TrigAngleRow("cot θ", "Not def.", "√3", "1", "1/√3", "0"),
    )

    val formulas: List<MathFormulaItem> = listOf(
        MathFormulaItem("f_rn_1", "math_ch01", "Real Numbers", "Other Chapters",
            "HCF(a, b) × LCM(a, b) = a × b",
            "Valid for any two positive integers a and b (not directly for three numbers).",
            "If HCF(26, 91) = 13, then LCM = (26 × 91) / 13 = 182."),
        MathFormulaItem("f_poly_1", "math_ch02", "Polynomials", "Other Chapters",
            "α + β = −b / a   |   α·β = c / a",
            "For quadratic polynomial p(x) = ax² + bx + c (a ≠ 0) with zeroes α and β."),
        MathFormulaItem("f_poly_2", "math_ch02", "Polynomials", "Other Chapters",
            "p(x) = k [ x² − (α + β)x + αβ ]",
            "Construct a quadratic polynomial when sum and product of zeroes are given."),
        MathFormulaItem("f_lin_1", "math_ch03", "Pair of Linear Equations", "Pair of Linear Equations",
            "a₁/a₂ ≠ b₁/b₂  →  Unique Solution",
            "Lines intersect at one point; pair is consistent and independent."),
        MathFormulaItem("f_lin_2", "math_ch03", "Pair of Linear Equations", "Pair of Linear Equations",
            "a₁/a₂ = b₁/b₂ = c₁/c₂  →  Infinite Solutions",
            "Coincident lines; pair is consistent and dependent."),
        MathFormulaItem("f_lin_3", "math_ch03", "Pair of Linear Equations", "Pair of Linear Equations",
            "a₁/a₂ = b₁/b₂ ≠ c₁/c₂  →  No Solution",
            "Parallel lines; pair is inconsistent."),
        MathFormulaItem("f_quad_1", "math_ch04", "Quadratic Equations", "Quadratic Equations",
            "ax² + bx + c = 0   (a ≠ 0)",
            "Standard form of a quadratic equation."),
        MathFormulaItem("f_quad_2", "math_ch04", "Quadratic Equations", "Quadratic Equations",
            "x = [ −b ± √(b² − 4ac) ] / 2a",
            "Quadratic formula (Sridharacharya formula) when discriminant D ≥ 0."),
        MathFormulaItem("f_quad_3", "math_ch04", "Quadratic Equations", "Quadratic Equations",
            "D = b² − 4ac",
            "D > 0: 2 distinct real roots | D = 0: 2 equal real roots (−b/2a) | D < 0: No real roots."),
        MathFormulaItem("f_ap_1", "math_ch05", "Arithmetic Progressions", "Arithmetic Progressions",
            "aₙ = a + (n − 1)d",
            "nth term of an AP with first term a and common difference d = a₂ − a₁."),
        MathFormulaItem("f_ap_2", "math_ch05", "Arithmetic Progressions", "Arithmetic Progressions",
            "Sₙ = (n / 2) [ 2a + (n − 1)d ]",
            "Sum of first n terms of an AP. Alternate form: Sₙ = (n / 2)(a + l) where l = last term."),
        MathFormulaItem("f_ap_3", "math_ch05", "Arithmetic Progressions", "Arithmetic Progressions",
            "1 + 2 + 3 + … + n = n(n + 1) / 2",
            "Sum of first n positive integers. Also aₙ = Sₙ − Sₙ₋₁."),
        MathFormulaItem("f_tri_1", "math_ch06", "Triangles", "Triangles",
            "DE ∥ BC  ⇒  AD / DB = AE / EC",
            "Basic Proportionality Theorem (Thales Theorem) in ΔABC."),
        MathFormulaItem("f_tri_2", "math_ch06", "Triangles", "Triangles",
            "AA  |  SSS  |  SAS Similarity",
            "Two triangles are similar if corresponding angles are equal and corresponding sides are proportional."),
        MathFormulaItem("f_cg_1", "math_ch07", "Coordinate Geometry", "Other Chapters",
            "d = √[ (x₂ − x₁)² + (y₂ − y₁)² ]",
            "Distance formula between points P(x₁, y₁) and Q(x₂, y₂). From origin: √(x² + y²)."),
        MathFormulaItem("f_cg_2", "math_ch07", "Coordinate Geometry", "Other Chapters",
            "P(x, y) = ( (m₁x₂ + m₂x₁)/(m₁ + m₂), (m₁y₂ + m₂y₁)/(m₁ + m₂) )",
            "Section formula for internal division in ratio m₁ : m₂. Midpoint: ((x₁+x₂)/2, (y₁+y₂)/2)."),
        MathFormulaItem("f_trig_1", "math_ch08", "Trigonometry", "Trigonometry",
            "sin θ = Opp/Hyp  |  cos θ = Adj/Hyp  |  tan θ = Opp/Adj",
            "Reciprocals: cosec θ = 1/sin θ, sec θ = 1/cos θ, cot θ = 1/tan θ."),
        MathFormulaItem("f_trig_2", "math_ch08", "Trigonometry", "Trigonometry",
            "sin²θ + cos²θ = 1",
            "Derived: sin²θ = 1 − cos²θ and cos²θ = 1 − sin²θ."),
        MathFormulaItem("f_trig_3", "math_ch08", "Trigonometry", "Trigonometry",
            "1 + tan²θ = sec²θ   |   1 + cot²θ = cosec²θ",
            "Also tan θ = sin θ / cos θ and cot θ = cos θ / sin θ."),
        MathFormulaItem("f_circ_1", "math_ch10", "Circles", "Other Chapters",
            "OP ⊥ XY   &   PA = PB",
            "Radius is perpendicular to tangent at point of contact; tangents from external point P are equal."),
        MathFormulaItem("f_arc_1", "math_ch11", "Areas Related to Circles", "Other Chapters",
            "Arc = (θ/360°)×2πr   |   Sector = (θ/360°)×πr²",
            "Area of minor segment = Area of sector − Area of ΔOAB."),
        MathFormulaItem("f_sav_1", "math_ch12", "Surface Areas & Volumes", "Other Chapters",
            "Cylinder: CSA = 2πrh, TSA = 2πr(r + h), V = πr²h",
            "Use π = 22/7 unless 3.14 is stated."),
        MathFormulaItem("f_sav_2", "math_ch12", "Surface Areas & Volumes", "Other Chapters",
            "Cone: CSA = πrl, TSA = πr(r + l), V = (1/3)πr²h",
            "Slant height l = √(r² + h²)."),
        MathFormulaItem("f_sav_3", "math_ch12", "Surface Areas & Volumes", "Other Chapters",
            "Sphere: SA = 4πr², V = (4/3)πr³  |  Hemisphere: TSA = 3πr², V = (2/3)πr³",
            "Curved surface area of hemisphere = 2πr²."),
        MathFormulaItem("f_stat_1", "math_ch13", "Statistics", "Statistics",
            "Mean x̄ = Σ(fᵢxᵢ) / Σfᵢ",
            "Class mark xᵢ = (Upper limit + Lower limit) / 2."),
        MathFormulaItem("f_stat_2", "math_ch13", "Statistics", "Statistics",
            "Mode = l + [ (f₁ − f₀) / (2f₁ − f₀ − f₂) ] × h",
            "l = lower limit of modal class, f₁ = modal freq, f₀ = preceding, f₂ = succeeding, h = class size."),
        MathFormulaItem("f_stat_3", "math_ch13", "Statistics", "Statistics",
            "Median = l + [ ((n/2) − cf) / f ] × h",
            "Empirical relationship: 3 Median = Mode + 2 Mean."),
        MathFormulaItem("f_prob_1", "math_ch14", "Probability", "Probability",
            "P(E) = Favourable outcomes / Total outcomes",
            "0 ≤ P(E) ≤ 1 and P(E) + P(Ē) = 1.")
    )

    val workedProblems: List<WorkedMathProblem> = listOf(
        WorkedMathProblem(
            id = "wp_quad_1",
            chapterId = "math_ch04",
            topicTag = "Quadratic Equations",
            marks = 2,
            difficulty = "Board Standard",
            question = "Find the roots of 2x² − 7x + 3 = 0 using the quadratic formula.",
            steps = listOf(
                "Compare with ax² + bx + c = 0: a = 2, b = −7, c = 3.",
                "Compute discriminant: D = b² − 4ac = (−7)² − 4(2)(3) = 49 − 24 = 25.",
                "Since D > 0, there are two distinct real roots.",
                "Apply x = [−b ± √D] / 2a = [7 ± √25] / (2 × 2) = (7 ± 5) / 4.",
                "Therefore x = (7 + 5)/4 = 12/4 = 3 or x = (7 − 5)/4 = 2/4 = 1/2."
            ),
            finalAnswer = "x = 3  or  x = 1/2"
        ),
        WorkedMathProblem(
            id = "wp_quad_2",
            chapterId = "math_ch04",
            topicTag = "Quadratic Equations",
            marks = 3,
            difficulty = "Board Standard",
            question = "Find the value of k for which the quadratic equation kx(x − 2) + 6 = 0 has two equal real roots.",
            steps = listOf(
                "Expand into standard form: kx² − 2kx + 6 = 0 (k ≠ 0).",
                "Identify coefficients: a = k, b = −2k, c = 6.",
                "For equal real roots, discriminant D = b² − 4ac = 0.",
                "(−2k)² − 4(k)(6) = 0  ⇒  4k² − 24k = 0  ⇒  4k(k − 6) = 0.",
                "Since k cannot be 0 (otherwise the equation is not quadratic), k = 6."
            ),
            finalAnswer = "k = 6"
        ),
        WorkedMathProblem(
            id = "wp_lin_1",
            chapterId = "math_ch03",
            topicTag = "Pair of Linear Equations",
            marks = 2,
            difficulty = "Foundation",
            question = "Solve the pair of linear equations by elimination: 3x + 2y = 11 and 2x − y = 5.",
            steps = listOf(
                "Label equations: (1) 3x + 2y = 11,  (2) 2x − y = 5.",
                "Multiply equation (2) by 2 to match y-coefficients: (3) 4x − 2y = 10.",
                "Add (1) and (3): (3x + 4x) + (2y − 2y) = 11 + 10  ⇒  7x = 21  ⇒  x = 3.",
                "Substitute x = 3 into (2): 2(3) − y = 5  ⇒  6 − y = 5  ⇒  y = 1."
            ),
            finalAnswer = "x = 3, y = 1"
        ),
        WorkedMathProblem(
            id = "wp_ap_1",
            chapterId = "math_ch05",
            topicTag = "Arithmetic Progressions",
            marks = 3,
            difficulty = "Board Standard",
            question = "Find the sum of the first 20 terms of the arithmetic progression 5, 9, 13, 17, …",
            steps = listOf(
                "First term a = 5, common difference d = 9 − 5 = 4, number of terms n = 20.",
                "Use formula: Sₙ = (n/2)[2a + (n − 1)d].",
                "S₂₀ = (20/2)[2(5) + (20 − 1)(4)] = 10 × [10 + 19 × 4].",
                "S₂₀ = 10 × [10 + 76] = 10 × 86 = 860."
            ),
            finalAnswer = "S₂₀ = 860"
        ),
        WorkedMathProblem(
            id = "wp_ap_2",
            chapterId = "math_ch05",
            topicTag = "Arithmetic Progressions",
            marks = 3,
            difficulty = "HOTS",
            question = "How many two-digit numbers are divisible by 7?",
            steps = listOf(
                "First two-digit multiple of 7 is 14; last is 98.",
                "AP formed: 14, 21, 28, …, 98 with a = 14, d = 7, aₙ = 98.",
                "98 = 14 + (n − 1) × 7  ⇒  84 = 7(n − 1)  ⇒  n − 1 = 12.",
                "Therefore n = 13."
            ),
            finalAnswer = "13 two-digit numbers"
        ),
        WorkedMathProblem(
            id = "wp_tri_1",
            chapterId = "math_ch06",
            topicTag = "Triangles",
            marks = 2,
            difficulty = "Foundation",
            question = "In ΔABC, DE ∥ BC with AD = 3 cm, DB = 4.5 cm, and AE = 2.4 cm. Find EC.",
            steps = listOf(
                "Given DE ∥ BC in ΔABC.",
                "By Basic Proportionality Theorem (Thales Theorem): AD / DB = AE / EC.",
                "Substitute values: 3 / 4.5 = 2.4 / EC.",
                "Simplify 3 / 4.5 = 2 / 3  ⇒  EC = (2.4 × 3) / 2 = 3.6 cm."
            ),
            finalAnswer = "EC = 3.6 cm"
        ),
        WorkedMathProblem(
            id = "wp_trig_1",
            chapterId = "math_ch08",
            topicTag = "Trigonometry",
            marks = 3,
            difficulty = "Board Standard",
            question = "Evaluate: 2 tan²45° + cos²30° − sin²60°.",
            steps = listOf(
                "Recall standard values: tan 45° = 1, cos 30° = √3/2, sin 60° = √3/2.",
                "Substitute: 2(1)² + (√3/2)² − (√3/2)².",
                "Simplify: 2(1) + 3/4 − 3/4 = 2."
            ),
            finalAnswer = "2"
        ),
        WorkedMathProblem(
            id = "wp_trig_2",
            chapterId = "math_ch08",
            topicTag = "Trigonometry",
            marks = 3,
            difficulty = "HOTS",
            question = "Prove the identity: (sec θ − tan θ)² = (1 − sin θ) / (1 + sin θ).",
            steps = listOf(
                "Start with LHS = (sec θ − tan θ)².",
                "Convert to sin and cos: (1/cos θ − sin θ/cos θ)² = (1 − sin θ)² / cos²θ.",
                "Replace cos²θ = 1 − sin²θ = (1 − sin θ)(1 + sin θ).",
                "Cancel common factor (1 − sin θ): (1 − sin θ) / (1 + sin θ) = RHS."
            ),
            finalAnswer = "LHS = RHS (Hence proved)"
        ),
        WorkedMathProblem(
            id = "wp_stat_1",
            chapterId = "math_ch13",
            topicTag = "Statistics",
            marks = 3,
            difficulty = "Board Standard",
            question = "If the mean of a distribution is 24 and the mode is 18, find the median using the empirical relationship.",
            steps = listOf(
                "Empirical formula: 3 × Median = Mode + 2 × Mean.",
                "Substitute Mean = 24 and Mode = 18: 3 × Median = 18 + 2(24).",
                "3 × Median = 18 + 48 = 66  ⇒  Median = 66 / 3 = 22."
            ),
            finalAnswer = "Median = 22"
        ),
        WorkedMathProblem(
            id = "wp_prob_1",
            chapterId = "math_ch14",
            topicTag = "Probability",
            marks = 2,
            difficulty = "Foundation",
            question = "A bag contains 4 red balls, 6 blue balls, and 5 green balls. One ball is drawn at random. Find the probability it is (i) blue, (ii) not red.",
            steps = listOf(
                "Total balls = 4 + 6 + 5 = 15.",
                "(i) P(blue) = 6 / 15 = 2 / 5.",
                "(ii) P(red) = 4 / 15, so P(not red) = 1 − 4/15 = 11 / 15."
            ),
            finalAnswer = "(i) 2/5   (ii) 11/15"
        )
    )
}
