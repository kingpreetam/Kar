package com.example.data.curriculum

import androidx.compose.ui.graphics.Color
import com.example.ui.theme.SubjectAmber
import com.example.ui.theme.SubjectBlue
import com.example.ui.theme.SubjectCoral
import com.example.ui.theme.SubjectIndigo
import com.example.ui.theme.SubjectPurple
import com.example.ui.theme.SubjectSlate
import com.example.ui.theme.SubjectTeal

data class SslcSubject(
    val id: String,
    val name: String,
    val shortName: String,
    val code: String,
    val maxMarks: Int,
    val examDurationMinutes: Int,
    val isLanguage: Boolean,
    val accentColor: Color,
    val description: String,
    val chapters: List<SslcChapter>
)

data class SslcChapter(
    val id: String,
    val subjectId: String,
    val number: Int,
    val unit: String,
    val title: String,
    val weightageMarks: Int,
    val summary: String,
    val keyPoints: List<String>
)

data class ModelPaperSlot(
    val slotNumber: Int, // 1..24
    val subjectId: String,
    val paperIndexInSubject: Int, // 1..4
    val defaultTitle: String,
    val examYear: Int = 2027
)

data class ExamTip(
    val id: String,
    val category: String,
    val title: String,
    val detail: String,
    val actionNote: String
)

object KarnatakaSyllabusData {

    val previousExamYears: List<Int> = listOf(
        2026, 2025, 2024, 2023, 2022, 2021, 2020, 2019, 2018, 2017
    )

    val daysOfWeek: List<String> = listOf("Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun")

    val allSubjects: List<SslcSubject> = listOf(
        SslcSubject(
            id = "mathematics",
            name = "Mathematics",
            shortName = "Maths",
            code = "81-E",
            maxMarks = 80,
            examDurationMinutes = 195,
            isLanguage = false,
            accentColor = SubjectBlue,
            description = "NCERT-aligned Karnataka SSLC Class 10 Mathematics (80 theory + 20 internal).",
            chapters = listOf(
                SslcChapter("math_ch01", "mathematics", 1, "Number Systems", "Real Numbers", 4,
                    "Fundamental Theorem of Arithmetic, HCF & LCM using prime factorization, and proving irrationality of √2, √3, √5.",
                    listOf("Every composite number can be expressed uniquely as a product of primes.", "For any two positive integers a and b: HCF(a, b) × LCM(a, b) = a × b.", "Use proof by contradiction to show √p is irrational for prime p.")),
                SslcChapter("math_ch02", "mathematics", 2, "Algebra", "Polynomials", 4,
                    "Geometrical meaning of zeroes, relationship between zeroes and coefficients of quadratic polynomials.",
                    listOf("Sum of zeroes (α + β) = −b/a; Product of zeroes (αβ) = c/a.", "A quadratic polynomial with zeroes α, β is k[x² − (α + β)x + αβ].", "Degree n polynomial has at most n real zeroes.")),
                SslcChapter("math_ch03", "mathematics", 3, "Algebra", "Pair of Linear Equations in Two Variables", 8,
                    "Graphical representation, consistency conditions, substitution method, and elimination method.",
                    listOf("a₁/a₂ ≠ b₁/b₂ → intersecting lines (unique solution, consistent).", "a₁/a₂ = b₁/b₂ = c₁/c₂ → coincident lines (infinitely many solutions).", "a₁/a₂ = b₁/b₂ ≠ c₁/c₂ → parallel lines (no solution, inconsistent).")),
                SslcChapter("math_ch04", "mathematics", 4, "Algebra", "Quadratic Equations", 6,
                    "Standard form ax² + bx + c = 0, factorization, quadratic formula, discriminant and nature of roots.",
                    listOf("Quadratic Formula: x = [−b ± √(b² − 4ac)] / 2a.", "Discriminant D = b² − 4ac decides root nature.", "D > 0: two distinct real roots; D = 0: two equal real roots; D < 0: no real roots.")),
                SslcChapter("math_ch05", "mathematics", 5, "Algebra", "Arithmetic Progressions", 8,
                    "nth term formula, sum of first n terms, finding common difference, and real-life word problems.",
                    listOf("nth term: aₙ = a + (n − 1)d.", "Sum of n terms: Sₙ = (n/2)[2a + (n − 1)d] = (n/2)(a + l).", "aₙ = Sₙ − Sₙ₋₁ for n ≥ 2.")),
                SslcChapter("math_ch06", "mathematics", 6, "Geometry", "Triangles", 8,
                    "Basic Proportionality Theorem (Thales Theorem), AA/SSS/SAS similarity criteria, and proof questions.",
                    listOf("BPT: A line parallel to one side of a triangle divides the other two sides in the same ratio.", "Always write Given, To Prove, Construction, and Proof neatly for 4-mark theorems.", "AA similarity criterion is most frequently tested in KSEAB board proofs.")),
                SslcChapter("math_ch07", "mathematics", 7, "Coordinate Geometry", "Coordinate Geometry", 5,
                    "Distance formula, section formula (internal division), and midpoint formula.",
                    listOf("Distance d = √[(x₂ − x₁)² + (y₂ − y₁)²].", "Distance from origin = √(x² + y²).", "Section formula: ((m₁x₂ + m₂x₁)/(m₁ + m₂), (m₁y₂ + m₂y₁)/(m₁ + m₂)).")),
                SslcChapter("math_ch08", "mathematics", 8, "Trigonometry", "Introduction to Trigonometry", 6,
                    "Trigonometric ratios of acute angles, values at 0°, 30°, 45°, 60°, 90°, and fundamental identities.",
                    listOf("sin²θ + cos²θ = 1", "1 + tan²θ = sec²θ", "1 + cot²θ = cosec²θ")),
                SslcChapter("math_ch09", "mathematics", 9, "Trigonometry", "Some Applications of Trigonometry", 4,
                    "Heights and distances using angles of elevation and depression with labeled right-triangle diagrams.",
                    listOf("Draw a clean diagram showing line of sight, horizontal level, and angle.", "Angle of depression equals alternate interior angle of elevation.", "Use √3 ≈ 1.732 only if specified in the question.")),
                SslcChapter("math_ch10", "mathematics", 10, "Geometry", "Circles", 5,
                    "Tangent properties: tangent perpendicular to radius at point of contact; equal tangents from external point.",
                    listOf("Theorem 1: Tangent ⊥ radius at point of contact (3-mark important).", "Theorem 2: Lengths of tangents drawn from an external point to a circle are equal.", "Only two tangents can be drawn from an external point.")),
                SslcChapter("math_ch11", "mathematics", 11, "Mensuration", "Areas Related to Circles", 4,
                    "Length of an arc, area of a sector, and area of minor/major segments.",
                    listOf("Arc length = (θ/360°) × 2πr.", "Area of sector = (θ/360°) × πr².", "Area of segment = Area of sector − Area of corresponding triangle.")),
                SslcChapter("math_ch12", "mathematics", 12, "Mensuration", "Surface Areas and Volumes", 6,
                    "CSA, TSA, and volume of combinations of cubes, cuboids, cylinders, cones, spheres, and hemispheres.",
                    listOf("CSA of cone = πrl where slant height l = √(r² + h²).", "Volume of sphere = (4/3)πr³; hemisphere = (2/3)πr³.", "Always write correct units: cm² for area, cm³ for volume.")),
                SslcChapter("math_ch13", "mathematics", 13, "Statistics", "Statistics", 6,
                    "Mean (direct, assumed mean, step-deviation), median, and mode of grouped frequency distributions.",
                    listOf("Mean x̄ = Σfᵢxᵢ / Σfᵢ.", "Mode = l + [(f₁ − f₀)/(2f₁ − f₀ − f₂)] × h.", "Median = l + [((n/2) − cf)/f] × h; Empirical rule: 3 Median = Mode + 2 Mean.")),
                SslcChapter("math_ch14", "mathematics", 14, "Probability", "Probability", 3,
                    "Theoretical probability, complementary events, coins, dice, and standard deck of 52 playing cards.",
                    listOf("0 ≤ P(E) ≤ 1 always.", "P(E) + P(not E) = 1.", "Sum of probabilities of all elementary events is 1."))
            )
        ),
        SslcSubject(
            id = "science",
            name = "Science",
            shortName = "Science",
            code = "83-E",
            maxMarks = 80,
            examDurationMinutes = 195,
            isLanguage = false,
            accentColor = SubjectTeal,
            description = "Integrated Physics, Chemistry, and Biology (80 theory + 20 internal).",
            chapters = listOf(
                SslcChapter("sci_ch01", "science", 1, "Chemistry", "Chemical Reactions and Equations", 6,
                    "Balancing equations, combination, decomposition, displacement, double displacement, redox, corrosion, rancidity.",
                    listOf("Law of conservation of mass requires equal atoms on both sides.", "Thermal, electrolytic, and photolytic decomposition examples are high-yield.", "Oxidation = gain of O₂ or loss of H₂; Reduction = loss of O₂ or gain of H₂.")),
                SslcChapter("sci_ch02", "science", 2, "Chemistry", "Acids, Bases and Salts", 6,
                    "Indicators, reactions with metals/carbonates, pH scale, washing soda, baking soda, bleaching powder, Plaster of Paris.",
                    listOf("pH < 7 acidic, pH = 7 neutral, pH > 7 basic.", "Plaster of Paris: CaSO₄·½H₂O prepared by heating gypsum at 373 K.", "Chlor-alkali process gives NaOH, Cl₂ (anode), and H₂ (cathode).")),
                SslcChapter("sci_ch03", "science", 3, "Chemistry", "Metals and Non-metals", 6,
                    "Physical/chemical properties, reactivity series, ionic bonding, extraction of metals, refining & alloys.",
                    listOf("Amphoteric oxides (Al₂O₃, ZnO) react with both acids and bases.", "Roasting heats sulphide ores in excess air; calcination heats carbonate ores in limited air.", "Galvanisation protects iron using a zinc layer.")),
                SslcChapter("sci_ch04", "science", 4, "Chemistry", "Carbon and its Compounds", 7,
                    "Covalent bonding, catenation, homologous series, functional groups, IUPAC naming, ethanol, ethanoic acid, soaps & detergents.",
                    listOf("Alkanes: CₙH₂ₙ₊₂, Alkenes: CₙH₂ₙ, Alkynes: CₙH₂ₙ₋₂.", "Esterification: ethanol + ethanoic acid → sweet-smelling ester + water.", "Soaps form scum with hard water (Ca²⁺/Mg²⁺); detergents remain effective.")),
                SslcChapter("sci_ch05", "science", 5, "Biology", "Life Processes", 7,
                    "Nutrition (autotrophic/heterotrophic), respiration (aerobic/anaerobic), double circulation, and excretion in humans/plants.",
                    listOf("Draw labeled diagrams of human heart, nephron, open/closed stomata, and excretory system.", "Double circulation keeps oxygenated and deoxygenated blood separate.", "Xylem transports water upward; phloem translocates food bidirectionally.")),
                SslcChapter("sci_ch06", "science", 6, "Biology", "Control and Coordination", 6,
                    "Neuron structure, reflex arc, human brain regions, plant tropisms, phytohormones, and endocrine glands.",
                    listOf("Cerebrum = thinking/memory; Cerebellum = posture/balance; Medulla = involuntary actions.", "Insulin (pancreas) lowers blood sugar; Adrenaline triggers fight-or-flight.", "Auxin promotes phototropism; Abscisic acid inhibits growth.")),
                SslcChapter("sci_ch07", "science", 7, "Biology", "How do Organisms Reproduce?", 6,
                    "Asexual modes (fission, budding, spore formation, regeneration), flower reproduction, human reproductive system, contraception.",
                    listOf("DNA copying creates variations necessary for species survival.", "Practice labeled longitudinal section of a flower and germination of pollen on stigma.", "Double fertilization yields zygote and endosperm in flowering plants.")),
                SslcChapter("sci_ch08", "science", 8, "Biology", "Heredity", 5,
                    "Mendel's monohybrid & dihybrid crosses, dominant/recessive traits, and sex determination in humans.",
                    listOf("Monohybrid F₂ phenotypic ratio = 3:1; genotypic ratio = 1:2:1.", "Dihybrid F₂ phenotypic ratio = 9:3:3:1.", "Human sex is determined by father's chromosome (X or Y).")),
                SslcChapter("sci_ch09", "science", 9, "Physics", "Light – Reflection and Refraction", 7,
                    "Ray diagrams for spherical mirrors & lenses, mirror/lens formulas, magnification, Snell's law, and power of a lens.",
                    listOf("Mirror formula: 1/v + 1/u = 1/f; Lens formula: 1/v − 1/u = 1/f.", "Power P = 1/f (in metres), SI unit dioptre (D).", "Follow New Cartesian Sign Convention strictly for numericals.")),
                SslcChapter("sci_ch10", "science", 10, "Physics", "The Human Eye and the Colourful World", 5,
                    "Defects of vision (myopia, hypermetropia, presbyopia), dispersion through prism, scattering & Tyndall effect.",
                    listOf("Myopia corrected with concave lens; Hypermetropia with convex lens.", "Blue sky is caused by Rayleigh scattering of shorter wavelengths.", "Twinkling of stars is caused by atmospheric refraction.")),
                SslcChapter("sci_ch11", "science", 11, "Physics", "Electricity", 7,
                    "Ohm's law, resistivity, series & parallel resistor combinations, Joule's law of heating, electric power & kWh.",
                    listOf("V = IR; R = ρl/A.", "Series: Rₛ = R₁ + R₂; Parallel: 1/Rₚ = 1/R₁ + 1/R₂.", "Power P = VI = I²R = V²/R; 1 kWh = 3.6 × 10⁶ J.")),
                SslcChapter("sci_ch12", "science", 12, "Physics", "Magnetic Effects of Electric Current", 6,
                    "Field lines around bar magnet/solenoid, right-hand thumb rule, Fleming's left-hand rule, domestic circuits & fuse.",
                    listOf("Magnetic field lines never intersect each other.", "Solenoid acts like a bar magnet with uniform field inside.", "Earthing wire (green) prevents electric shocks from metallic appliances.")),
                SslcChapter("sci_ch13", "science", 13, "Biology", "Our Environment", 6,
                    "Ecosystem components, food chains, 10% energy transfer law, biological magnification, ozone depletion & waste management.",
                    listOf("Only 10% of energy moves from one trophic level to the next.", "CFCs deplete stratospheric ozone (O₃) which blocks UV rays.", "Separate biodegradable and non-biodegradable wastes."))
            )
        ),
        SslcSubject(
            id = "social_science",
            name = "Social Science",
            shortName = "Social",
            code = "85-E",
            maxMarks = 80,
            examDurationMinutes = 195,
            isLanguage = false,
            accentColor = SubjectAmber,
            description = "History, Political Science, Sociology, Geography, Economics & Business Studies (including India Map).",
            chapters = listOf(
                SslcChapter("soc_ch01", "social_science", 1, "History", "Advent of Europeans to India", 4,
                    "Fall of Constantinople (1453), Vasco da Gama (1498), Carnatic Wars, Battle of Plassey (1757), Battle of Buxar (1764).",
                    listOf("Dual Government introduced in Bengal by Robert Clive after Buxar.", "Vasco da Gama reached Kappad near Calicut in 1498.")),
                SslcChapter("soc_ch02", "social_science", 2, "History", "The Extension of British Rule & Impact", 5,
                    "Anglo-Maratha & Anglo-Sikh wars, Subsidiary Alliance, Doctrine of Lapse, Permanent Settlement, Ryotwari & Mahalwari.",
                    listOf("Lord Wellesley introduced Subsidiary Alliance; Lord Dalhousie introduced Doctrine of Lapse.", "Lord Cornwallis introduced Zamindari (Permanent Settlement) in 1793.")),
                SslcChapter("soc_ch03", "social_science", 3, "History", "Opposition to British Rule in Karnataka", 5,
                    "Hyder Ali, Tipu Sultan (4 Anglo-Mysore Wars), Kittur Rani Chennamma, Sangolli Rayanna, Dondiya Wagh & Halagali Bedas.",
                    listOf("Treaty of Srirangapatna (1792) ended Third Anglo-Mysore War.", "Sangolli Rayanna fought courageously for the independence of Kittur.")),
                SslcChapter("soc_ch04", "social_science", 4, "History", "Social and Religious Reform Movements", 5,
                    "Brahmo Samaj, Arya Samaj, Prarthana Samaj, Satyashodhak Samaj, Ramakrishna Mission, Aligarh Movement & Sri Narayana Guru.",
                    listOf("Raja Ram Mohan Roy fought to abolish Sati (1829).", "Swami Vivekananda established Ramakrishna Mission in 1897.")),
                SslcChapter("soc_ch05", "social_science", 5, "History", "The First War of Indian Independence & Freedom Struggle", 8,
                    "1857 revolt causes/effects, INC formation (1885), Moderates, Radicals, Gandhian Era, Quit India (1942), INA & Post-1947 integration.",
                    listOf("Non-Cooperation (1920), Civil Disobedience/Dandi March (1930), Quit India (1942).", "Sardar Vallabhbhai Patel integrated 562 princely states.")),
                SslcChapter("soc_ch06", "social_science", 6, "Political Science", "Challenges of India & World Organizations", 7,
                    "Communalism, illiteracy, corruption, gender equality, India's foreign policy, Panchsheel, UN organs & specialized agencies.",
                    listOf("UNO formed on 24 October 1945; HQ in New York.", "Six principal organs include General Assembly, Security Council & ICJ.")),
                SslcChapter("soc_ch07", "social_science", 7, "Sociology", "Social Stratification, Work & Collective Behaviour", 6,
                    "Abolition of untouchability (Article 17), division of labour, organized vs unorganized sector, Chipko & Appiko movements.",
                    listOf("Appiko movement began in Salyani village of Uttara Kannada (1983).", "Article 17 abolishes untouchability in all forms.")),
                SslcChapter("soc_ch08", "social_science", 8, "Geography", "India – Physiography, Climate, Soils & Rivers", 12,
                    "Physiographic divisions, monsoon seasons, soil types, forest conservation, river valley projects & India map locations.",
                    listOf("82½° E longitude is Indian Standard Time (IST).", "Practice Bhakra Nangal, Hirakud, Tungabhadra, Kosi & Narmada on India outline map.")),
                SslcChapter("soc_ch09", "social_science", 9, "Geography", "Agriculture, Minerals, Transport & Industries", 10,
                    "Kharif/Rabi/Zaid crops, iron ore/manganese/bauxite, Golden Quadrilateral, major ports, iron & steel, IT hub Bengaluru.",
                    listOf("Bengaluru is known as the Silicon Valley of India.", "Kharif sown with onset of south-west monsoon.")),
                SslcChapter("soc_ch10", "social_science", 10, "Economics", "Economy, Rural Development & Public Finance", 9,
                    "Five-Year Plans, NITI Aayog, Green Revolution, Panchayat Raj (73rd Amendment), direct/indirect taxes, fiscal deficit & GST.",
                    listOf("M.S. Swaminathan led India's Green Revolution.", "Budget classifies expenditure into Revenue and Capital.")),
                SslcChapter("soc_ch11", "social_science", 11, "Business Studies", "Bank Transactions, Entrepreneurship & Consumer Education", 9,
                    "Types of bank accounts, RBI functions, entrepreneur traits, Consumer Protection Act & District/State/National Commissions.",
                    listOf("World Consumers' Rights Day is celebrated on March 15.", "RBI is the central bank of India ('Bankers' Bank')."))
            )
        ),
        SslcSubject(
            id = "first_lang_english",
            name = "First Language English",
            shortName = "English (1st)",
            code = "14-E",
            maxMarks = 100,
            examDurationMinutes = 195,
            isLanguage = true,
            accentColor = SubjectIndigo,
            description = "Karnataka SSLC First Language English: Prose, Poetry, Non-detail, Grammar & Composition (100 marks).",
            chapters = listOf(
                SslcChapter("eng1_ch01", "first_lang_english", 1, "Prose", "A Wrong Man in Workers' Paradise", 8,
                    "Rabindranath Tagore's satire contrasting utilitarian busyness with the joyful value of art and imagination.",
                    listOf("Theme: Art has intrinsic value beyond purely practical labour.", "Focus on the girl of the silent torrent and the painted pitcher.")),
                SslcChapter("eng1_ch02", "first_lang_english", 2, "Prose", "The Elixir of Life", 7,
                    "Sir C.V. Raman emphasizes plain water as the true elixir sustaining agriculture, civilization, and preventing soil erosion.",
                    listOf("Compare Libyan desert with the fertile Nile valley.", "Key causes & preventive methods of soil erosion.")),
                SslcChapter("eng1_ch03", "first_lang_english", 3, "Prose", "The Gift of the Magi", 8,
                    "O. Henry's classic story of Jim and Della sacrificing their prized treasures out of selfless love.",
                    listOf("Irony: Della sells her hair for a watch chain; Jim sells his watch for combs.", "They are called the wisest among all gift-givers.")),
                SslcChapter("eng1_ch04", "first_lang_english", 4, "Prose", "Louis Pasteur, Conqueror of Disease", 7,
                    "E.H. Carter outlines Pasteur's germ theory, pasteurization, anthrax & rabies vaccination.",
                    listOf("Pasteurization heats liquids to destroy harmful bacteria.", "Pasteur rejected spontaneous generation.")),
                SslcChapter("eng1_ch05", "first_lang_english", 5, "Prose", "What is Moral Action?", 6,
                    "Mahatma Gandhi explains that truly moral acts stem from conscience, free will, and absence of selfish fear.",
                    listOf("A mechanical or fear-driven act is non-moral.", "Contrast King Richard II, St. Francis Xavier, and Alexander.")),
                SslcChapter("eng1_ch06", "first_lang_english", 6, "Poetry", "Core Poems & Memorization", 16,
                    "To a Pair of Sarus Cranes, Abraham Lincoln's Letter, Vachana (Basavanna), Lochinvar, A Poison Tree, C.L.M., Buttoo.",
                    listOf("Memorize 'Vachana' (The Temple and the Body) and 'C.L.M.' accurately with punctuation.", "Revise figures of speech: simile, metaphor, personification, alliteration, synecdoche.")),
                SslcChapter("eng1_ch07", "first_lang_english", 7, "Grammar & Writing", "Grammar, Letter & Essay Writing", 28,
                    "Active/passive voice, reported speech, degrees of comparison, clauses, formal/informal letters, précis & essays.",
                    listOf("Follow strict KSEAB letter format: From, Date, To, Subject, Salutation, Body, Subscription.", "Revise question tags, framing questions, and if-clauses."))
            )
        ),
        SslcSubject(
            id = "second_lang_english",
            name = "Second Language English",
            shortName = "English (2nd)",
            code = "31-E",
            maxMarks = 80,
            examDurationMinutes = 180,
            isLanguage = true,
            accentColor = SubjectPurple,
            description = "Configurable language subject: Prose, Poetry, Supplementary Reading, Grammar & Composition.",
            chapters = listOf(
                SslcChapter("eng2_ch01", "second_lang_english", 1, "Prose", "A Hero", 8,
                    "R.K. Narayan's humorous tale of Swami proving his courage accidentally by biting a notorious burglar.",
                    listOf("Father challenges Swami to sleep alone in the office room.", "Focus on extract-based 3-mark reference-to-context questions.")),
                SslcChapter("eng2_ch02", "second_lang_english", 2, "Prose", "There's a Girl by the Tracks!", 8,
                    "Baleshwar Mishra's selfless humanity in rescuing Roma Talreja from Mumbai railway tracks.",
                    listOf("Theme: Compassion and civic responsibility in big cities.", "Role of the tempo-truck driver and Dr. Anil Agarwal.")),
                SslcChapter("eng2_ch03", "second_lang_english", 3, "Prose", "Gentleman of Rio en Medio", 7,
                    "Don Anselmo's dignity and principle that the orchard trees belonged to every child of the village.",
                    listOf("He refused extra money for extra acres, upholding his word.")),
                SslcChapter("eng2_ch04", "second_lang_english", 4, "Prose", "Dr. B.R. Ambedkar & The Concert", 10,
                    "Ambedkar's voracious reading & constitutional vision; Smita fulfilling Anant's dream to hear Pandit Ravi Shankar.",
                    listOf("Ambedkar called the 'Symbol of Revolt' by Nehru.", "Pandit Ravi Shankar and Ustad Allah Rakha performed at Aunt Sushila's home.")),
                SslcChapter("eng2_ch05", "second_lang_english", 5, "Poetry", "Memorization & Poetry Summaries", 15,
                    "Grandma Climbs a Tree, Quality of Mercy, I am the Land, The Song of India, Jazz Poem Two, The Blind Boy.",
                    listOf("Memorize 'Quality of Mercy' (14 lines) and 'The Blind Boy' accurately.", "Practice 4-mark summary writing for Grandma Climbs a Tree.")),
                SslcChapter("eng2_ch06", "second_lang_english", 6, "Grammar", "Vocabulary, Editing & Profile Writing", 20,
                    "Collocations, syllabification, parts of speech, infinitives, editing passages, profile writing & picture description.",
                    listOf("Practice 1-mark syllabification and combining sentences with too...to / so...that."))
            )
        ),
        SslcSubject(
            id = "kannada",
            name = "Kannada",
            shortName = "Kannada",
            code = "01-K / 33-K",
            maxMarks = 80,
            examDurationMinutes = 180,
            isLanguage = true,
            accentColor = SubjectCoral,
            description = "Karnataka SSLC Kannada (configurable as Second/Third/First Language; app UI remains in English).",
            chapters = listOf(
                SslcChapter("kan_ch01", "kannada", 1, "Prose", "Yuddha, Shabari & Vyaghra Geethe (Overview)", 16,
                    "Core Karnataka SSLC prose themes, character sketches, and English-medium study guides for key exam extracts.",
                    listOf("Revise author names, literary works, and time periods for 3-mark reference questions.", "Practice clean paragraph structuring in Kannada script.")),
                SslcChapter("kan_ch02", "kannada", 2, "Poetry", "Sankalpa Geethe, Hakki Harutide & Halagali Bedaru", 16,
                    "Memorization poems, central messages, and poetic appreciation guides.",
                    listOf("Practice exact spelling (shuddha baraha) for 4-mark memorization stanzas.", "Review Vachana and Keerthane themes.")),
                SslcChapter("kan_ch03", "kannada", 3, "Grammar", "Kannada Vyakarana (Sandhi, Samasa, Alankara)", 20,
                    "Structured English-medium revision guide for Sandhi, Samasa, Tatsama-Tadbhava, Vibhakti Pratyaya, Chandas & Alankara.",
                    listOf("Distinguish Kannada sandhis (Lopa, Agama, Adeshal) vs Sanskrit sandhis.", "Master Bhamini & Vardhaka Shatpadi matra counting.")),
                SslcChapter("kan_ch04", "kannada", 4, "Composition", "Letter Writing & Essay Formats", 14,
                    "Official/personal letter templates and high-scoring essay outlines for board exams.",
                    listOf("Include introduction, 3 clear body paragraphs, and concise conclusion."))
            )
        ),
        SslcSubject(
            id = "hindi",
            name = "Hindi",
            shortName = "Hindi",
            code = "61-H",
            maxMarks = 80,
            examDurationMinutes = 180,
            isLanguage = true,
            accentColor = SubjectSlate,
            description = "Karnataka SSLC Third Language Hindi (English-medium guidance, grammar rules & exam pattern).",
            chapters = listOf(
                SslcChapter("hin_ch01", "hindi", 1, "Prose", "Kashmiri Seb, Gillu, Mera Bachpan & Satya Ki Mahima", 18,
                    "Key prose summaries, moral lessons, author profiles, and expected 2/3-mark questions.",
                    listOf("Premchand's 'Kashmiri Seb' highlights consumer awareness.", "Mahadevi Verma's 'Gillu' portrays empathy for animals.")),
                SslcChapter("hin_ch02", "hindi", 2, "Poetry", "Matribhumi, Tulsi Ke Dohe, Abhinav Manushya & Samay Ki Pehchan", 16,
                    "Important dohas for memorization, poetic meanings, and central themes.",
                    listOf("Practice Tulsidas and Surdas dohas with bhavarth (meaning).")),
                SslcChapter("hin_ch03", "hindi", 3, "Grammar", "Hindi Vyakarana (Vilom, Paryayvachi, Sandhi, Samas, Karak)", 22,
                    "Complete grammar revision table: Ling, Vachan, Kaal, Preranaarthak Kriya, Muhavare & Anuvaad (Translation).",
                    listOf("Focus on Kannada/English-to-Hindi translation rules for 4 guaranteed marks.")),
                SslcChapter("hin_ch04", "hindi", 4, "Composition", "Patra Lekhan & Nibandh Lekhan", 12,
                    "Leave application, formal complaint letters, and essays on environment, internet, and national integration.",
                    listOf("Follow clean salutation and date placement per KSEAB marking scheme."))
            )
        )
    )

    fun subjectById(id: String): SslcSubject =
        allSubjects.firstOrNull { it.id == id } ?: allSubjects.first()

    fun allChapters(): List<SslcChapter> = allSubjects.flatMap { it.chapters }

    fun chapterById(id: String): SslcChapter? = allChapters().firstOrNull { it.id == id }

    /**
     * All 24 official KSEAB SSLC Model Question Paper slots (4 model papers × 6 core board subjects = 24).
     * Never pre-populated with fake PDF files — each slot maps to an admin-uploaded authentic paper when available.
     */
    val all24ModelPaperSlots: List<ModelPaperSlot> = buildList {
        val coreSix = listOf(
            "first_lang_english" to "First Language English",
            "second_lang_english" to "Second Language English / Alt. Lang",
            "kannada" to "Kannada",
            "mathematics" to "Mathematics",
            "science" to "Science",
            "social_science" to "Social Science",
        )
        var slot = 1
        for ((subId, subTitle) in coreSix) {
            for (paperNum in 1..4) {
                add(
                    ModelPaperSlot(
                        slotNumber = slot,
                        subjectId = subId,
                        paperIndexInSubject = paperNum,
                        defaultTitle = "$subTitle — Model Paper $paperNum (Slot #$slot of 24)",
                        examYear = 2027
                    )
                )
                slot++
            }
        }
    }

    val examPreparationTips: List<ExamTip> = listOf(
        ExamTip(
            "tip_1", "Time Management", "Master the 15-Minute Reading Time",
            "KSEAB provides 15 extra minutes to read the question paper before writing. Categorize internal-choice questions immediately and mark the ones you know best.",
            "Reserve the final 15 minutes strictly for checking units, signs, and question numbers."
        ),
        ExamTip(
            "tip_2", "Mathematics", "Show Step-by-Step Working & Theorems",
            "Board evaluators award step marks even if a final arithmetic slip occurs. For Geometry theorems (BPT, AA similarity, Tangent theorems), always write Data, To Prove, Construction, and Proof with a neat pencil diagram.",
            "Box every final answer with units (cm², cm³, sq. units)."
        ),
        ExamTip(
            "tip_3", "Science", "Score Full Marks in Diagrams & Equations",
            "Practice drawing neat, proportional pencil diagrams for Human Heart, Nephron, Open/Closed Stomata, Electric Circuit, and Ray Diagrams with horizontal right-aligned labels.",
            "Always write balanced chemical equations with physical state symbols where relevant."
        ),
        ExamTip(
            "tip_4", "Social Science", "Write Point-Wise Answers & Practice the India Map",
            "For 3-mark and 4-mark questions, avoid dense essays. Write 6–8 crisp bullet points underlining key dates, treaties, names, and constitutional articles. Practice 25+ high-frequency India outline map locations.",
            "Aim for 5/5 in the map question every single time."
        ),
        ExamTip(
            "tip_5", "Languages", "Nail Memorization Poems & Letter Formats",
            "Guaranteed full marks come from memorization stanzas (zero spelling or punctuation errors), formal letter layout, profile writing, and grammar transformations.",
            "Recite and write one memorization poem every Sunday."
        ),
        ExamTip(
            "tip_6", "Revision Strategy", "Solve Authentic Papers Under Exam Conditions",
            "Once official 2027 model papers and 2017–2026 previous-year papers are uploaded or imported, solve one full paper every weekend using a real 3-hour timer and compare against official KSEAB key answers.",
            "Maintain an error notebook for mistakes you repeat."
        ),
        ExamTip(
            "tip_7", "Well-being", "Sleep 7–8 Hours & Use Active Recall",
            "Rereading textbooks passively creates false confidence. Close the book after each chapter, write down formulas from memory, take a quick 10-question mock test, and sleep on time so memory consolidates.",
            "Short 45-minute focused blocks beat 4-hour tired marathons."
        )
    )
}
