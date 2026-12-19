package com.example.data.catalog

internal val plantTreatmentProtocolsPart2: List<PlantTreatmentProtocol> = listOf(
    // ── PASSION FRUIT ──
    PlantTreatmentProtocol(
        slug = "passion-woodiness-virus",
        targetProblem = "Passion Fruit Woodiness Virus (PWV) & Aphids",
        swahiliTitle = "Virusi ya Kuganda kwa Matunda (PWV) na Vidukari",
        kind = "disease",
        category = CropHealthCategory.VIRAL.label,
        affectedCrops = listOf("Passion Fruits"),
        regionNotes = "Major constraint in Uasin Gishu, Elgeyo Marakwet, Meru, Murang'a, Embu & Trans Nzoia.",
        keySymptoms = "Hard thick misshapen woody fruit rind with very little juice pulp, yellow-green mosaic mottled crinkled leaves, stunted shoot tips.",
        culturalAndOrganicControl = "Plant ONLY certified grafted virus-free seedlings (purple on resistant yellow rootstock); sterilize pruning shears in bleach (1:4) or 70% alcohol between EVERY vine; establish maize/napier barrier borders; apply neem/potassium soap to deter aphids.",
        recommendedRegisteredClasses = "NO chemical cures PWV inside the vine. Manage aphid vectors on young non-blooming shoots only with soft oils, Azadirachtin, or registered selective aphicides (e.g., Flonicamid/Acetamiprid per label). Never spray during peak bee pollination.",
        applicationTiming = "Enforce tool sanitation at EVERY pruning session; protect young vines intensively before bloom.",
        safetyAndPhiNote = "Passion fruit relies on bees & carpenter bees — never spray broad insecticides onto open flowers.",
        referenceSources = "KALRO / KEPHIS / CABI PlantwisePlus",
        treatmentSteps = listOf(
            TreatmentStep(1, "Inspect Fruit & Shoots", "Check for thick woody bumpy fruits with shrunk pulp and mosaic curled shoot tips.", "Kagua matunda magumu yenye maganda manene na majani yenye mabaka ya njano."),
            TreatmentStep(2, "Sterilize Pruning Tools", "Keep a bleach (1:4) or 70% alcohol dip bottle on your belt and wipe shears between EVERY vine.", "Chovya mkasi kwenye jiki (1:4) au alkoholi kati ya kila mti wa marakwet unapokata."),
            TreatmentStep(3, "Remove Infected Vines", "Cut off and remove severely woody symptomatic vines so they stop serving as viral sources.", "Ng'oa na ondoa mimea iliyoathirika vibaya kuzuia kuambukiza mingine."),
            TreatmentStep(4, "Barrier & Aphid Deterrence", "Grow tall maize/napier border strips and spray neem oil or potassium soap on non-blooming flushes.", "Panda mahindi/nyasi za napier pembeni na nyunyiza mwarobaini au sabuni laini."),
            TreatmentStep(5, "Replant Clean Grafted Stock", "Replace lost vines only with certified clean grafted seedlings away from old cucurbit/weed hosts.", "Panda upya miche iliyopandikizwa na kuthibitishwa haina virusi.")
        ),
        remedyChecklist = listOf(
            RemedyChecklistItem("graft_clean", "Cultural", "Plant certified grafted virus-free seedlings", "Panda miche iliyopandikizwa isiyo na virusi", "Always check nursery"),
            RemedyChecklistItem("tool_dip", "Cultural", "Bleach/alcohol dip pruning shears between EVERY vine", "Safisha mkasi kwa jiki/alkoholi kati ya kila mmea", "Stops mechanical PWV spread"),
            RemedyChecklistItem("border_row", "Cultural", "Establish maize/napier windbreak aphid barrier", "Weka ukanda wa mahindi/napier pembeni", "Intercepts winged aphids"),
            RemedyChecklistItem("neem_pwv", "Organic", "Neem oil / potassium soap for mild aphid pressure", "Mwarobaini au sabuni laini dhidi ya vidukari", "Bee-friendly pre-bloom"),
            RemedyChecklistItem("no_cure_aphid", "Chemical", "Selective aphicide only pre-bloom (no PWV cure)", "Dawa teule ya vidukari kabla ya maua pekee", "Protect carpenter bees")
        )
    ),
    PlantTreatmentProtocol(
        slug = "passion-brown-spot-fusarium",
        targetProblem = "Passion Brown Spot (Alternaria) & Fusarium Wilt",
        swahiliTitle = "Madoa ya Kahawia na Mnyauko wa Fusarium (Marakwet)",
        kind = "disease",
        category = CropHealthCategory.FUNGAL.label,
        affectedCrops = listOf("Passion Fruits"),
        regionNotes = "High-rainfall highland & humid Rift Valley passion orchards.",
        keySymptoms = "Circular reddish-brown leaf spots with dark rings and sunken fruit blotches (Brown Spot); sudden yellowing, vascular browning inside stem base, and rapid vine collapse (Fusarium Wilt).",
        culturalAndOrganicControl = "Use Fusarium-resistant yellow passion rootstock; keep stem collars dry with raised beds/drip; prune tangled overhanging laterals for sunlight and airflow; remove fallen infected leaves and fruits.",
        recommendedRegisteredClasses = "Brown Spot: rotate protective Mancozeb (M03), Copper oxychloride (M01), or Chlorothalonil (M05) with Azoxystrobin (11) or Difenoconazole (3) during prolonged rains. Fusarium Wilt has no curative fungicide — rely on grafting and Trichoderma soil care.",
        applicationTiming = "Start preventive Brown Spot sprays at onset of wet seasons; maintain rotation every 2 rounds.",
        safetyAndPhiNote = "Follow export/juice processor PHI strictly; wear PPE when spraying overhead trellises.",
        referenceSources = "KALRO / PCPB / FAO",
        treatmentSteps = listOf(
            TreatmentStep(1, "Separate Brown Spot vs Wilt", "Brown Spot makes brown leaf/fruit spots; Fusarium turns internal stem wood reddish-brown and wilts whole vines.", "Tofautisha madoa ya majani (Brown Spot) na mnyauko wa shina la ndani (Fusarium)."),
            TreatmentStep(2, "Prune Tangled Laterals", "Thin hanging vine curtains to allow rapid morning dew drying and light penetration.", "Punguza matawi yaliyosongamana ili mwanga na hewa vikaushe umande haraka."),
            TreatmentStep(3, "Sanitize Orchard Floor", "Collect spotted fallen leaves/fruits and bury or compost thoroughly off-plot.", "Kusanya majani na matunda yenye madoa na uyafukie mbali."),
            TreatmentStep(4, "Organic Soil & Collar Care", "Avoid wet mulch touching the graft union; drench young root zones with Trichoderma biocontrol.", "Usiweke matandazo mabichi kwenye shina; weka kuvu rafiki ya Trichoderma udongoni."),
            TreatmentStep(5, "Rotate Foliar Fungicides", "For Brown Spot in wet weather, alternate FRAC M01/M03/M05 with FRAC 3 or 11 strictly per label.", "Kwa madoa wakati wa mvua, pishana FRAC M01/M03/M05 na FRAC 3 au 11.")
        ),
        remedyChecklist = listOf(
            RemedyChecklistItem("yellow_root", "Cultural", "Use Fusarium-resistant yellow passion rootstock", "Tumia shina sugu la marakwet ya njano", "Essential vs wilt"),
            RemedyChecklistItem("prune_air", "Cultural", "Prune tangled vines & keep collar clear of wet mulch", "Pogoa matawi na weka shina kavu bila matandazo", "Drops humidity"),
            RemedyChecklistItem("trichoderma_pass", "Biological", "Trichoderma soil drench around establishment root zone", "Trichoderma kwenye udongo wa mizizi", "Supports root defence"),
            RemedyChecklistItem("manc_copper", "Chemical", "Mancozeb (M03) or Copper (M01) for Brown Spot", "Mancozeb (M03) au shaba (M01) kwa madoa", "Preventive wet season"),
            RemedyChecklistItem("frac_pass", "Chemical", "Rotate Azoxystrobin (11) / Triazole (3) — check PHI", "Pishana Azoxystrobin (11) na Triazole (3) — PHI", "No cure for Fusarium")
        )
    ),

    // ── PYRETHRUM ──
    PlantTreatmentProtocol(
        slug = "pyrethrum-bud-disease-root-rot",
        targetProblem = "Pyrethrum Bud Disease & Root Rot",
        swahiliTitle = "Ugonjwa wa Vitumba na Kuoza Mizizi (Pareto)",
        kind = "disease",
        category = CropHealthCategory.FUNGAL.label,
        affectedCrops = listOf("Pyrethrum"),
        regionNotes = "Cool misty highlands (Nyandarua, Nakuru, Elgeyo Marakwet, Meru, Kisii, Kericho).",
        keySymptoms = "Dark brown-black drooping unopened flower buds that dry hard and fail to open (Bud Disease); yellowing collapsing outer leaves with white cottony mycelium or blackened rotting crowns (Sclerotinia / Fusarium root rot).",
        culturalAndOrganicControl = "Plant clean high-altitude clonal splits on raised well-drained ridges; DO NOT bury central crowns; remove and burn blackened buds promptly; rotate fields out of pyrethrum after 3–4 years into cereals/grasses/legumes.",
        recommendedRegisteredClasses = "Rotate registered protectant fungicides during cool misty spikes (e.g., Copper oxychloride M01, Mancozeb M03, or Azoxystrobin FRAC 11) where approved by pyrethrum processors. Avoid unapproved persistent chemicals that contaminate pyrethrin extracts.",
        applicationTiming = "Inspect buds every 14 days during rainy/misty months; apply protectant sprays strictly after picking open flowers.",
        safetyAndPhiNote = "Pyrethrum extracts go into botanical products — check processor-approved active lists and exact PHI intervals.",
        referenceSources = "KALRO / PPCK / CABI",
        treatmentSteps = listOf(
            TreatmentStep(1, "Walk Field After Mist/Rain", "Check unopened green flower buds for dark black-brown bending and check yellowing clumps for crown rot.", "Kagua vitumba vya maua kwa weusi au kuinama na angalia mizizi iliyooza."),
            TreatmentStep(2, "Fix Crown Depth & Drainage", "Open drainage furrows in low wet spots and ensure splits sit with crowns slightly above soil level.", "Tengeneza mifereji ya maji na hakikisha shina la kati halizikwi chini ya udongo."),
            TreatmentStep(3, "Sanitary Bud Removal", "Pick off and destroy blackened buds and uprooted rotted clumps away from the field.", "Ondoa na haribu vitumba vyeusi pamoja na mashina yaliyooza mbali na shamba."),
            TreatmentStep(4, "Biocontrol & Crop Rotation", "Drench planting holes with Trichoderma; plan full 3–4 year rotation with maize, wheat, or potatoes.", "Tumia Trichoderma na zungusha mazao baada ya miaka 3–4 na nafaka au mikunde."),
            TreatmentStep(5, "Processor-Approved Fungicide", "If wet bud blight spreads, apply approved M01/M03 or FRAC 11 protectants strictly post-pick.", "Ugonjwa ukienea, nyunyiza dawa iliyoidhinishwa (M01/M03 au FRAC 11) baada ya kuvuna maua.")
        ),
        remedyChecklist = listOf(
            RemedyChecklistItem("clean_splits", "Cultural", "Plant certified clean splits with crown above soil", "Panda vipandikizi safi bila kuzika shina la kati", "Stops collar rot"),
            RemedyChecklistItem("rotate_4yr", "Cultural", "Rotate out of pyrethrum every 3–4 years", "Badilisha zao shambani kila miaka 3–4", "Breaks root-rot & nematodes"),
            RemedyChecklistItem("pick_black", "Cultural", "Pick & destroy blackened unopened buds immediately", "Ondoa na haribu vitumba vyeusi mara moja", "Reduces spores"),
            RemedyChecklistItem("trichoderma_pyr", "Biological", "Trichoderma soil care / well-cured compost", "Trichoderma na mboji iliyooza vizuri", "Strengthens root zone"),
            RemedyChecklistItem("approved_fung", "Chemical", "Processor-approved Copper (M01) / Mancozeb (M03)", "Dawa iliyoidhinishwa na kiwanda (M01/M03)", "Spray after harvest pick")
        )
    ),
    PlantTreatmentProtocol(
        slug = "pyrethrum-thrips-mites",
        targetProblem = "Pyrethrum Thrips & Red Spider Mites",
        swahiliTitle = "Vithiripi na Utitiri Mwekundu wa Pareto",
        kind = "pest",
        category = CropHealthCategory.MITES_OTHER_PESTS.label,
        affectedCrops = listOf("Pyrethrum"),
        regionNotes = "Flaring during dry sunny spells across Rift Valley & Central highland fields.",
        keySymptoms = "Silvery bronze scarred leaves with tiny dark specks (thrips); fine webbing under leaves, yellowing stippled foliage and stunted dusty flower heads (spider mites).",
        culturalAndOrganicControl = "Keep fields weed-free and well-mulched to hold dry-season moisture; overhead/clear-water misting knocks down dusty mite outbreaks in small plots; spray potassium insecticidal soap, neem oil, or wettable sulfur.",
        recommendedRegisteredClasses = "Use only processor-approved selective miticides/insecticides (e.g., Wettable Sulfur M02, Abamectin IRAC 6, or Spinosad IRAC 5) rotated carefully to avoid disrupting beneficial predatory mites and export residue limits.",
        applicationTiming = "Treat dry-spell hotspots early in the morning under leaf undersides; stop before picking mature flowers.",
        safetyAndPhiNote = "Never contaminate harvested pyrethrum flowers with unapproved residues; always honour PHI.",
        referenceSources = "KALRO / PPCK / PCPB",
        treatmentSteps = listOf(
            TreatmentStep(1, "Tap-Test for Thrips & Mites", "Gently tap flower buds/leaves onto white paper during dry spells to spot moving thrips or red mites.", "Tikisa maua/majani juu ya karatasi nyeupe wakati wa ukavu kuona vithiripi na utitiri."),
            TreatmentStep(2, "Weed & Mulch Moisture", "Clear grassy host weeds along field borders and apply light mulch to curb dust and drought stress.", "Punguza magugu mipakani na weka matandazo mepesi kupunguza vumbi na ukavu."),
            TreatmentStep(3, "Organic Knockdown", "Apply potassium soap, neem oil, or wettable sulfur thoroughly to leaf undersides on dry-weather hotspots.", "Nyunyiza sabuni ya potasiamu, mafuta ya mwarobaini au salfa chini ya majani."),
            TreatmentStep(4, "Targeted Hotspot Rotation", "Only if economic threshold is crossed, rotate selective IRAC 5 / IRAC 6 approved by your processor.", "Endapo mashambulizi ni makali, tumia IRAC 5 au 6 iliyoidhinishwa na kiwanda."),
            TreatmentStep(5, "Post-Spray Harvest Gap", "Respect PHI completely and pick mature horizontal-petal flowers into clean airy baskets.", "Zingatia muda wa PHI na vuna maua yaliyokomaa kwenye vikapu safi.")
        ),
        remedyChecklist = listOf(
            RemedyChecklistItem("white_paper", "Cultural", "Scout dry-season hotspots via white-paper tap test", "Kagua mashambulizi kwa kutikisa juu ya karatasi nyeupe", "Catches outbreaks early"),
            RemedyChecklistItem("dust_mulch", "Cultural", "Control host weeds & mulch to suppress dust mites", "Ondoa magugu na weka matandazo kupunguza vumbi", "Lowers dry stress"),
            RemedyChecklistItem("soap_neem", "Organic", "Potassium soap or neem oil underside spray", "Sabuni ya potasiamu au mafuta ya mwarobaini", "Safe botanical match"),
            RemedyChecklistItem("sulfur_mite", "Organic", "Wettable sulfur (M02) for stubborn spider mites", "Salfa ya maji (M02) kwa utitiri sugu", "Avoid high midday heat"),
            RemedyChecklistItem("irac_pyr", "Chemical", "Processor-approved Spinosad (5) / Abamectin (6)", "Dawa iliyoidhinishwa Spinosad (5) / Abamectin (6)", "Strict PHI & residue care")
        )
    ),

    // ── COFFEE ──
    PlantTreatmentProtocol(
        slug = "coffee-berry-disease-cbd",
        targetProblem = "Coffee Berry Disease (CBD — Colletotrichum)",
        swahiliTitle = "Ugonjwa wa Punje za Kahawa (CBD)",
        kind = "disease",
        category = CropHealthCategory.FUNGAL.label,
        affectedCrops = listOf("Coffee"),
        regionNotes = "High-altitude (>1600 m) cool wet zones (Kiambu, Nyeri, Murang'a, Kirinyaga, Meru, Kisii).",
        keySymptoms = "Dark sunken black-brown spreading spots on young green berries causing shrivelled black mummified berries and early heavy berry drop.",
        culturalAndOrganicControl = "Establish resistant cultivars (Ruiru 11, Batian); prune bushes annually for open sunlit canopy; strip and destroy ALL mummified black berries after harvest ('mbuni stripping'); keep heavy organic mulch.",
        recommendedRegisteredClasses = "Follow CRI/KALRO rainy-season spray calendars: Copper-based protectants (Copper oxychloride / hydroxide / cuprous oxide, FRAC M01) or Chlorothalonil (M05) alternated with Azoxystrobin (11) or Pyraclostrobin/Difenoconazole where approved.",
        applicationTiming = "Protect green berries from pinhead stage through 16 weeks post-flowering during cool wet weather (monthly schedule).",
        safetyAndPhiNote = "Wear full PPE including respirator & goggles; observe wet-mill/export MRLs and PHI strictly.",
        referenceSources = "KALRO-CRI / PCPB / FAO",
        treatmentSteps = listOf(
            TreatmentStep(1, "Post-Harvest Stripping", "After final pick, strip and destroy all leftover dry/black mummified berries from branches and ground.", "Baada ya mavuno, ondoa na haribu punje zote zilizokauka na nyeusi mtini na ardhini."),
            TreatmentStep(2, "Annual Open Pruning", "Prune crowded interior branches so sunlight penetrates and morning mist dries fast across berries.", "Pogoa matawi ya ndani yaliyosongamana ili mwanga na hewa vikaushe umande."),
            TreatmentStep(3, "Establish Resistant Cultivars", "When gap-filling or establishing new blocks, plant Ruiru 11 or Batian resistant varieties.", "Unapopanda upya, chagua aina zinazostahimili CBD kama Ruiru 11 au Batian."),
            TreatmentStep(4, "Calendar Copper Protection", "On susceptible SL28/SL34 blocks, follow cooperative CRI Copper (M01) / M05 calendar starting before rains.", "Kwenye SL28/SL34, fuata ratiba ya CRI ya shaba (M01) au M05 kabla ya mvua kuanza."),
            TreatmentStep(5, "Rotate Systemic & Log Sprays", "Alternate protective sprays with approved FRAC 11 / FRAC 3 during prolonged wet cloud cover; record dates.", "Pishana dawa za kinga na FRAC 11 au 3 wakati wa mvua nyingi na andika tarehe.")
        ),
        remedyChecklist = listOf(
            RemedyChecklistItem("strip_mbuni", "Cultural", "Strip & destroy black mummified berries post-harvest", "Ondoa punje zote nyeusi baada ya mavuno", "Removes overwintering spores"),
            RemedyChecklistItem("prune_cbd", "Cultural", "Prune annually for open airflow & sunlight", "Pogoa kahawa kila mwaka kwa mwanga na hewa", "Cuts wet leaf duration"),
            RemedyChecklistItem("ruiru_batian", "Organic", "Gap-fill with CBD-resistant Ruiru 11 or Batian", "Panda Ruiru 11 au Batian zinazostahimili CBD", "Lowest chemical cost"),
            RemedyChecklistItem("copper_cbd", "Chemical", "CRI-scheduled Copper (M01) / Chlorothalonil (M05)", "Shaba (M01) au M05 kwa ratiba ya CRI", "Essential on SL28/SL34"),
            RemedyChecklistItem("rotate_cbd", "Chemical", "Rotate FRAC 11 / FRAC 3 during prolonged rains", "Pishana FRAC 11 au 3 mvua zikiendelea", "Follow factory PHI/MRL")
        )
    ),
    PlantTreatmentProtocol(
        slug = "coffee-leaf-rust-clr",
        targetProblem = "Coffee Leaf Rust (CLR — Hemileia vastatrix)",
        swahiliTitle = "Kutu ya Majani ya Kahawa (Coffee Leaf Rust)",
        kind = "disease",
        category = CropHealthCategory.FUNGAL.label,
        affectedCrops = listOf("Coffee"),
        regionNotes = "Widespread in warm mid-altitude coffee belts (1200–1700 m): Embu, Machakos, Kirinyaga, Meru, Bungoma.",
        keySymptoms = "Pale yellow translucent leaf spots turning into powdery bright-orange spore pustules on leaf undersides, causing premature leaf fall and weak cherry fill.",
        culturalAndOrganicControl = "Plant resistant Ruiru 11 / Batian; prune for airflow and avoid over-shading; balance soil nutrition (potassium/magnesium + organic compost); mulch heavily to cut stress.",
        recommendedRegisteredClasses = "CRI-recommended rotation: Copper oxychloride / cuprous oxide (FRAC M01) as protective base, rotated with approved triazole/strobilurin (FRAC 3 / FRAC 11) targeting leaf undersides during rainy flushes.",
        applicationTiming = "Spray before onset of long & short rains; direct nozzles upward to coat leaf undersides.",
        safetyAndPhiNote = "Wear goggles, gloves & mask when spraying under dense bushes; strictly obey PHI.",
        referenceSources = "KALRO-CRI / CABI / PCPB",
        treatmentSteps = listOf(
            TreatmentStep(1, "Check Leaf Undersides", "Turn over yellowing leaves on lower branches looking for dusty bright-orange spore patches.", "Geuza majani yanayogeuka njano kutafuta unga wa rangi ya chungwa chini yake."),
            TreatmentStep(2, "Prune & Balance Shade", "Thin excess shade trees and prune lower skirts so leaves dry swiftly and spray reaches undersides.", "Punguza kivuli kizito na matawi ya chini ili majani yakauke haraka."),
            TreatmentStep(3, "Boost Tree Nutrition", "Feed balanced compost/manure plus potassium & magnesium based on soil/leaf test so trees retain foliage.", "Ongeza mboji na potasiamu/magnesiamu kulingana na kipimo cha udongo."),
            TreatmentStep(4, "Preventive Copper Underside", "Apply registered Copper protectant (M01) aiming nozzles UPWARD onto leaf undersides before rains.", "Nyunyiza shaba (M01) ukielekeza pua juu chini ya majani kabla ya mvua."),
            TreatmentStep(5, "Curative Rotation if Needed", "If rust exceeds CRI action threshold, rotate approved FRAC 3 / FRAC 11 and plant Ruiru 11/Batian long-term.", "Kutu ikizidi kiwango, pishana FRAC 3 au 11 na upande aina sugu baadaye.")
        ),
        remedyChecklist = listOf(
            RemedyChecklistItem("shade_prune", "Cultural", "Prune lower canopy & thin excessive shade", "Pogoa matawi ya chini na punguza kivuli kizito", "Improves drying"),
            RemedyChecklistItem("nutrition_clr", "Organic", "Organic mulch + balanced soil-test nutrition", "Matandazo na mbolea ya uwiano (udongo)", "Prevents stress drop"),
            RemedyChecklistItem("resistant_clr", "Cultural", "Replace declining SL blocks with Ruiru 11 / Batian", "Badilisha miti dhaifu kwa Ruiru 11 / Batian", "Durable CLR resistance"),
            RemedyChecklistItem("copper_under", "Chemical", "Copper protectant (M01) aimed at leaf undersides", "Shaba (M01) chini ya majani kabla ya mvua", "Coats spore sites"),
            RemedyChecklistItem("frac3_11_clr", "Chemical", "Registered FRAC 3 / FRAC 11 rotated per CRI", "FRAC 3 au 11 kwa mzunguko wa CRI", "Check PHI before pick")
        )
    ),
    PlantTreatmentProtocol(
        slug = "coffee-berry-borer-antestia",
        targetProblem = "Coffee Berry Borer (CBB) & Antestia Bug",
        swahiliTitle = "Fukunyuku wa Punje (CBB) na Mdudu Antestia",
        kind = "pest",
        category = CropHealthCategory.INSECT_PESTS.label,
        affectedCrops = listOf("Coffee"),
        regionNotes = "All warm & mid-altitude Arabica/Robusta belts across Kenya, Uganda, Tanzania & Rwanda.",
        keySymptoms = "Tiny neat circular pinhole right at the tip (navel) of cherries with sawdust dust (CBB); blackened withered shoots, fan-shaped multiple branching, and 'potato-taste' damaged beans (Antestia).",
        culturalAndOrganicControl = "Clean stripping of leftover dry berries off trees AND ground between seasons (breaks CBB survival!); hang alcohol-baited CBB bottle traps (methanol:ethanol); prune open bushes (Antestia hates light); apply Beauveria bassiana biocontrol.",
        recommendedRegisteredClasses = "Only when scouting crosses CRI economic threshold (e.g. >2 Antestia bugs/tree or >5% bored berries): rotate registered selective options (e.g., IRAC 15/28/pyrethroid alternatives approved by cooperative/export MRLs). Avoid broad routine sprays.",
        applicationTiming = "Strip berries cleanly right after harvest; set alcohol traps 4 weeks before pinhead stage.",
        safetyAndPhiNote = "Protect bees during white coffee flowering; obey cooperative wet-mill PHI & MRL rules.",
        referenceSources = "KALRO-CRI / ICIPE / FAO",
        treatmentSteps = listOf(
            TreatmentStep(1, "Post-Harvest Sanitation", "Strip every remaining dry cherry ('mbuni') from trees and rake fallen cherries off the ground.", "Ondoa punje zote kavu zilizobaki mitini na ardhini baada ya kuvuna."),
            TreatmentStep(2, "Alcohol Trap Monitoring", "Hang red methanol/ethanol bottle traps (10–20/ha) at chest height to catch emerging female borers.", "Tundika mitego ya chupa yenye alkoholi (methanol/ethanol) kukamata fukunyuku."),
            TreatmentStep(3, "Antestia Canopy Check", "Prune dense foliage (Antestia hides in cool shade) and scout 10 random trees gently before rains.", "Pogoa majani mazito na kagua miti 10 kwa nasibu kuhesabu wadudu wa Antestia."),
            TreatmentStep(4, "Beauveria Biocontrol", "Spray Beauveria bassiana fungus onto berry clusters in cool humid evenings to infect CBB adults.", "Nyunyiza kuvu rafiki ya Beauveria bassiana jioni yenye unyevu."),
            TreatmentStep(5, "Threshold-Only Chemical", "Spray cooperative-approved registered insecticide ONLY if scouting exceeds CRI threshold — never during bloom.", "Nyunyiza dawa iliyoidhinishwa endapo hesabu itavuka kiwango cha CRI pekee.")
        ),
        remedyChecklist = listOf(
            RemedyChecklistItem("strip_ground", "Cultural", "Strip tree & ground cherries cleanly after harvest", "Kusanya punje zote mitini na chini baada ya kuvuna", "Cuts CBB by 80%+"),
            RemedyChecklistItem("alcohol_trap", "Cultural", "Hang methanol:ethanol CBB bottle traps", "Weka mitego ya chupa yenye alkoholi", "Low-cost smallholder trap"),
            RemedyChecklistItem("prune_antestia", "Cultural", "Prune dense shade to deter Antestia bugs", "Pogoa vichaka vizito kufukuza Antestia", "Protects bean cup quality"),
            RemedyChecklistItem("beauveria_cbb", "Biological", "Beauveria bassiana biocontrol on berry clusters", "Kuvu ya kibaiolojia Beauveria bassiana", "Safe organic option"),
            RemedyChecklistItem("cri_threshold", "Chemical", "Threshold-only cooperative-approved insecticide", "Dawa iliyoidhinishwa kiwango kikivukwa pekee", "No bloom sprays; PHI")
        )
    ),

    // ── TEA ──
    PlantTreatmentProtocol(
        slug = "tea-blister-mite-mosquito",
        targetProblem = "Tea Red Spider Mite, Mosquito Bug & Branch Canker",
        swahiliTitle = "Utitiri Mwekundu, Mdudu wa Chai na Kansa ya Matawi",
        kind = "pest",
        category = CropHealthCategory.MITES_OTHER_PESTS.label,
        affectedCrops = listOf("Tea"),
        regionNotes = "Kericho, Bomet, Nyamira, Kisii, Nandi, Kiambu, Murang'a, Embu & Meru highlands.",
        keySymptoms = "Bronzed dusty dry-season upper leaves (mites); dark brown sunken feeding lesions scorching young two-leaves-and-a-bud shoots (Helopeltis); rough swollen stem cankers & dieback.",
        culturalAndOrganicControl = "Regular plucking cycles remove Helopeltis eggs and mites; keep contour trenches & thick mulch for drought resilience; maintain healthy shade/windbreaks; sanitize pruning knives; neem oil/wettable sulfur only under factory guidelines.",
        recommendedRegisteredClasses = "Tea is strictly regulated for food safety — consult KTDA / TRI (Tea Research Institute) BEFORE applying ANY chemical. Approved targeted options (if cleared) must follow strict plucking-interval PHI rules.",
        applicationTiming = "Focus on post-pruning recovery and early dry-season perimeter scouting; NEVER spray unapproved products.",
        safetyAndPhiNote = "Strict factory/export MRL zero-tolerance rules apply — verify EVERY input with your tea factory agronomist.",
        referenceSources = "KALRO-TRI / KTDA / PCPB",
        treatmentSteps = listOf(
            TreatmentStep(1, "Inspect Plucking Table", "Walk row edges weekly checking for bronzed mite patches or black scorched young buds (Helopeltis).", "Kagua kingo za mistari kila wiki kutafuta majani ya shaba (utitiri) au chipukizi nyeusi."),
            TreatmentStep(2, "Maintain Plucking & Mulch", "Keep regular plucking rounds to remove eggs and add prunings/mulch to reduce dry-season mite stress.", "Endelea kuchuma kwa ratiba na weka matandazo ya matawi kupunguza msongo wa ukavu."),
            TreatmentStep(3, "Sanitary Pruning", "Cut out dead cankered branches cleanly during scheduled pruning and disinfect knives between blocks.", "Kata matawi yenye kansa wakati wa kupogoa na safisha visu kati ya mashamba."),
            TreatmentStep(4, "Organic Perimeter Support", "Check with factory before applying approved botanical/neem or wettable sulfur to severe border hotspots.", "Pata ushauri wa kiwanda kabla ya kutumia salfa au mwarobaini kwenye mipaka."),
            TreatmentStep(5, "Factory-Cleared Action Only", "Only apply TRI/KTDA-cleared chemicals and obey full plucking withholding period.", "Tumia dawa zilizoidhinishwa na TRI/KTDA pekee na zingatia muda wa kutochuma.")
        ),
        remedyChecklist = listOf(
            RemedyChecklistItem("pluck_cycle", "Cultural", "Keep consistent plucking rounds & remove scorched shoots", "Chuma kwa ratiba kuondoa mayai na chipukizi zilizoharibika", "Primary pest suppression"),
            RemedyChecklistItem("pruning_mulch", "Organic", "Retain pruning litter mulch & contour trenches", "Weka matandazo ya matawi na mifereji ya udongo", "Cuts dry mite flares"),
            RemedyChecklistItem("sanitize_tea", "Cultural", "Cut out branch cankers & sterilize pruning knives", "Kata matawi yenye kansa na safisha visu", "Protects bush frames"),
            RemedyChecklistItem("tri_consult", "Organic", "Check approved organic/botanical options with factory", "Thibitisha dawa za asili na mtaalamu wa kiwanda", "Protects tea export grade"),
            RemedyChecklistItem("ktda_phi", "Chemical", "TRI/KTDA-cleared products only + full withholding gap", "Dawa zilizoidhinishwa na TRI/KTDA pekee", "Strict MRL compliance")
        )
    ),

    // ── CASHEW ──
    PlantTreatmentProtocol(
        slug = "cashew-powdery-mildew-helopeltis",
        targetProblem = "Cashew Powdery Mildew & Helopeltis Bug",
        swahiliTitle = "Ukungu Mweupe (Mkorosho) na Mdudu Helopeltis",
        kind = "disease",
        category = CropHealthCategory.FUNGAL.label,
        affectedCrops = listOf("Cashew"),
        regionNotes = "Kilifi, Kwale, Lamu, Tana River, Mtwara & coastal cashew belts.",
        keySymptoms = "White powdery dusty coating on emerging flower panicles and tender shoots causing flower drop (Powdery Mildew); dark water-soaked sunken twig lesions oozing gum and scorched shoots (Helopeltis).",
        culturalAndOrganicControl = "Prune crowded canopies and deadwood post-harvest for airflow and sun; remove out-of-season water shoots that carry mildew; conserve weaver ants (Oecophylla longinoda) which naturally patrol against Helopeltis.",
        recommendedRegisteredClasses = "Powdery Mildew: Wettable Sulfur (FRAC M02) or registered systemic Triadimenol/Hexaconazole/Azoxystrobin (FRAC 3 / 11) timed to flowering flush. Helopeltis: targeted registered control on young flushes ONLY if weaver ants cannot suppress.",
        applicationTiming = "Treat mildew preventively at 2–3 week intervals from flower bud emergence through young nut set.",
        safetyAndPhiNote = "Never spray flowering cashew canopies during peak bee foraging; wear full respiratory PPE for sulfur dust.",
        referenceSources = "KALRO Mtwapa / TARI / FAO",
        treatmentSteps = listOf(
            TreatmentStep(1, "Post-Harvest Canopy Thinning", "Prune crossing interior branches and dead twigs so sunlight cuts humidity before dry-season bloom.", "Pogoa matawi yaliyosongamana na yaliyokauka baada ya mavuno kwa mwanga na hewa."),
            TreatmentStep(2, "Protect Weaver Ants", "Conserve natural red weaver ant nests (Oecophylla) across canopies — they eat Helopeltis bugs for free.", "Hifadhi viota vya maji-moto (weaver ants) kwani hula wadudu wa Helopeltis."),
            TreatmentStep(3, "Scout Flower Panicles", "Check emerging panicles weekly for dusty white powdery patches or black gum-oozing shoot tips.", "Kagua maua mapya kila wiki kutafuta unga mweupe au ncha nyeusi zinazotoa gundi."),
            TreatmentStep(4, "Preventive Sulfur / Fungicide", "Apply Wettable Sulfur (M02) or rotate registered FRAC 3 / 11 during vulnerable flowering flushes.", "Nyunyiza salfa (M02) au pishana FRAC 3/11 wakati maua yanapochipua."),
            TreatmentStep(5, "Bee-Safe Harvest Prep", "Spray only early morning/late evening avoiding bees and collect fallen dry nuts daily.", "Nyunyiza asubuhi/jioni bila kuwadhuru nyuki na kusanya korosho kila siku.")
        ),
        remedyChecklist = listOf(
            RemedyChecklistItem("thin_cashew", "Cultural", "Prune dense canopy & deadwood after harvest", "Pogoa matawi mazito baada ya mavuno", "Lowers mildew humidity"),
            RemedyChecklistItem("weaver_ants", "Biological", "Conserve beneficial weaver ants (Oecophylla) in trees", "Hifadhi sisimizi wa miti (weaver ants)", "Natural Helopeltis control"),
            RemedyChecklistItem("sulfur_cash", "Organic", "Wettable sulfur (M02) on early flower panicles", "Salfa ya maji (M02) kwenye maua machanga", "Check wind & eye PPE"),
            RemedyChecklistItem("frac_cashew", "Chemical", "Rotate registered FRAC 3 / 11 during severe mildew", "Pishana FRAC 3 au 11 ukungu ukizidi", "Protects nut set"),
            RemedyChecklistItem("bee_safe", "Cultural", "Spray cool evening only — protect pollinating bees", "Nyunyiza jioni pekee kulinda nyuki", "Boosts nut yields")
        )
    ),

    // ── TOMATOES & POTATOES ──
    PlantTreatmentProtocol(
        slug = "tomato-late-early-blight",
        targetProblem = "Tomato & Potato Late / Early Blight",
        swahiliTitle = "Baka Jekundu/Chelewa la Nyanya na Viazi (Blight)",
        kind = "disease",
        category = CropHealthCategory.FUNGAL.label,
        affectedCrops = listOf("Tomatoes", "Potatoes"),
        regionNotes = "Highland & rainy seasons across Nyandarua, Nakuru, Meru, Kirinyaga, Kajiado & Kiambu.",
        keySymptoms = "Concentric dark 'bull's-eye' rings on lower leaves (Early Blight); rapid water-soaked dark patches with white fuzzy underside mould in cool wet mornings (Late Blight).",
        culturalAndOrganicControl = "Stake and prune lower leaves 25 cm above soil; mulch beds to halt rain splash; use drip irrigation instead of overhead sprinklers; rotate out of Solanaceae for 2–3 seasons; plant tolerant varieties.",
        recommendedRegisteredClasses = "Preventive: Mancozeb (M03), Copper oxychloride (M01), or Chlorothalonil (M05). Systemic curative rotation in high wet risk: Metalaxyl-M + Mancozeb (4 + M03), Cymoxanil (27), Azoxystrobin (11), or Mandipropamid (40).",
        applicationTiming = "Apply preventive sprays before prolonged rain/fog; rotate FRAC groups every 2 sprays.",
        safetyAndPhiNote = "Observe exact PHI days (typically 3–14 days) before picking tomatoes; wear full PPE.",
        referenceSources = "CIP / KALRO / PCPB",
        treatmentSteps = listOf(
            TreatmentStep(1, "Stake & Clear Lower Leaves", "Tie tomatoes to stakes and trim lowest leaves within 25 cm of soil to halt rain-splash spores.", "Funga nyanya kwenye miti na kata majani ya chini sm 25 kutoka ardhini."),
            TreatmentStep(2, "Mulch & Switch to Drip", "Cover beds with dry grass mulch and water at soil level — stop evening overhead sprinkling.", "Weka matandazo makavu na mwagilia kwenye mizizi badala ya majani."),
            TreatmentStep(3, "Remove First Blighted Leaves", "Pick off dark spotted lower leaves into a bag before wet spores jump across the plot.", "Ondoa majani ya kwanza yenye madoa meusi kwenye mfuko kabla hayajaambukiza."),
            TreatmentStep(4, "Preventive Spray Before Rain", "Protect clean canopy with Mancozeb (M03) or Copper (M01) ahead of misty/rainy spells.", "Kinga mimea kwa Mancozeb (M03) au shaba (M01) kabla ya mvua/ukungu."),
            TreatmentStep(5, "Rotate Curatives & Honor PHI", "If wet blight persists, alternate FRAC 4/27/11/40 every 2 sprays and record PHI before harvest.", "Blight ikiendelea, pishana FRAC 4, 27, 11 au 40 na zingatia PHI kabla ya kuvuna.")
        ),
        remedyChecklist = listOf(
            RemedyChecklistItem("stake_prune", "Cultural", "Stake plants & prune lower leaves 25 cm above soil", "Funga nyanya na kata majani ya chini sm 25", "Stops soil splash"),
            RemedyChecklistItem("drip_mulch", "Cultural", "Mulch beds & avoid evening overhead watering", "Weka matandazo na epuka kunyunyiza maji majani jioni", "Keeps foliage dry"),
            RemedyChecklistItem("copper_tom", "Organic", "Copper oxychloride (M01) preventive barrier", "Shaba (M01) ya kinga kabla ya mvua", "Check organic certification"),
            RemedyChecklistItem("manc_tom", "Chemical", "Mancozeb (M03) / Chlorothalonil (M05) base", "Mancozeb (M03) au M05 ya msingi", "Rotate during rains"),
            RemedyChecklistItem("systemic_tom", "Chemical", "Rotate FRAC 4 / 27 / 11 / 40 — strictly obey PHI", "Pishana FRAC 4, 27, 11 au 40 — zingatia PHI", "Stops resistant blight")
        )
    ),
    PlantTreatmentProtocol(
        slug = "tomato-tuta-absoluta-whitefly",
        targetProblem = "Tuta absoluta (Leafminer) & Whiteflies",
        swahiliTitle = "Kipepeo wa Nyanya (Tuta absoluta) na Nzi Weupe",
        kind = "pest",
        category = CropHealthCategory.INSECT_PESTS.label,
        affectedCrops = listOf("Tomatoes", "Potatoes", "Capsicum"),
        regionNotes = "Open-field & greenhouse tomato hotspots across East Africa.",
        keySymptoms = "Wide papery translucent mines inside leaves and tiny pinholes/frass in green fruits (Tuta); clouds of whiteflies under leaves spreading leaf curl virus (TYLCV).",
        culturalAndOrganicControl = "Use insect netting on greenhouses; hang yellow sticky traps (whitefly) and water-pan delta pheromone traps (Tuta); remove/bury mined leaves and fruits; spray neem or Bacillus thuringiensis (Bt) early.",
        recommendedRegisteredClasses = "Tuta IRAC rotation: Emamectin benzoate (6), Chlorantraniliprole (28), Spinetoram/Spinosad (5), or Indoxacarb (22A). Whitefly: Pymetrozine (9B), Flonicamid (29), or Spiromesifen (23).",
        applicationTiming = "Start trapping at transplanting; NEVER spray the same IRAC group twice in a row.",
        safetyAndPhiNote = "Use respiratory & skin protection; strictly follow PHI before market harvest.",
        referenceSources = "ICIPE / FAO / PCPB",
        treatmentSteps = listOf(
            TreatmentStep(1, "Trap from Transplanting Day", "Place water-pan pheromone delta traps (Tuta) and yellow sticky cards (whitefly) on day 1.", "Weka mitego ya maji/pheromone ya Tuta na kadi za njano siku ya kupandikiza."),
            TreatmentStep(2, "Strip Mined Leaves & Fruits", "Hand-pick papery mined leaves and pinhole fruits into sealed bags — bury/solarize far away.", "Ondoa majani yenye michoro na matunda yenye matundu kwenye mfuko mkali."),
            TreatmentStep(3, "Netting & Organic Early Spray", "Seal greenhouse vents with insect netting; spray Bt or neem oil (azadirachtin) early in the cycle.", "Weka chandarua kwenye greenhouse na nyunyiza Bt au mafuta ya mwarobaini mapema."),
            TreatmentStep(4, "Strict IRAC Rotation", "Rotate registered IRAC 6, 28, 5, and 22A across generations — NEVER repeat the same mode back-to-back.", "Pishana IRAC 6, 28, 5 na 22A — usirudie dawa ileile mfululizo."),
            TreatmentStep(5, "Post-Harvest Destruction", "Clear and destroy crop residues immediately after final harvest to break Tuta carryover.", "Ondoa na haribu mabaki yote ya mimea mara tu baada ya mavuno ya mwisho.")
        ),
        remedyChecklist = listOf(
            RemedyChecklistItem("delta_traps", "Cultural", "Deploy Tuta pheromone water traps & yellow cards", "Weka mitego ya Tuta na kadi za njano", "From transplanting day"),
            RemedyChecklistItem("hand_mine", "Cultural", "Remove & bury mined leaves and pinhole fruits", "Ondoa na fukia majani/matunda yaliyoathirika", "Drops egg load"),
            RemedyChecklistItem("bt_neem", "Biological", "Bt (Bacillus thuringiensis) & neem oil early", "Bt au mafuta ya mwarobaini mapema", "Low resistance risk"),
            RemedyChecklistItem("tuta_irac", "Chemical", "Rotate Tuta IRAC 6 / 28 / 5 / 22A (no repeats)", "Pishana IRAC 6, 28, 5 na 22A bila kurudia", "Strictly check PHI"),
            RemedyChecklistItem("wf_irac", "Chemical", "Selective whitefly IRAC 9B / 29 / 23", "Dawa teule ya nzi weupe IRAC 9B / 29 / 23", "Cuts TYLCV virus")
        )
    ),

    // ── MAIZE & CEREALS ──
    PlantTreatmentProtocol(
        slug = "maize-fall-armyworm-ipm",
        targetProblem = "Fall Armyworm & African Stalk Borer",
        swahiliTitle = "Kiwavi Jeshi (Fall Armyworm) na Funza wa Shina",
        kind = "pest",
        category = CropHealthCategory.INSECT_PESTS.label,
        affectedCrops = listOf("Maize", "Sorghum", "Wheat"),
        regionNotes = "All maize-growing lowlands & highlands across East Africa.",
        keySymptoms = "Windowpane scraped leaves, ragged funnel shot-holes, wet sawdust-like frass inside whorl, inverted-Y head capsule on caterpillar.",
        culturalAndOrganicControl = "Push-Pull intercropping (Desmodium + Napier/Brachiaria border); plant early with rains; hand-crush egg masses; drop fine dry sand or wood ash into young whorls; use neem extracts or Bt/Beauveria.",
        recommendedRegisteredClasses = "Escalate ONLY if >20% young plants show fresh whorl damage: Emamectin benzoate (IRAC 6), Chlorantraniliprole (28), Spinetoram (5), or Lufenuron (15) aimed directly into the whorl.",
        applicationTiming = "Direct spray into the central whorl early morning or late evening at 2–6 weeks vegetative stage.",
        safetyAndPhiNote = "Follow livestock forage/silage withholding periods before feeding treated stover.",
        referenceSources = "FAO / ICIPE / CIMMYT",
        treatmentSteps = listOf(
            TreatmentStep(1, "Scout W-Pattern Early", "Walk a W-pattern weekly from Week 2 checking 50 plants for fresh shot-holes and wet sawdust frass.", "Kagua mimea 50 kwa mchoro wa W kuanzia wiki ya 2 kuona matundu na uchafu wa funza."),
            TreatmentStep(2, "Push-Pull & Hand-Crushing", "Intercrop Desmodium with Napier/Brachiaria border; hand-crush cream egg masses under leaves.", "Tumia mfumo wa Push-Pull (Desmodium + Napier) na ponda mayai chini ya majani."),
            TreatmentStep(3, "Smallholder Ash / Sand / Bio", "Drop fine dry sand/wood ash into young infested whorls or spray neem / Bt biopesticide.", "Weka mchanga mkavu au majivu kwenye kilele au nyunyiza mwarobaini / Bt."),
            TreatmentStep(4, "Threshold Whorl Spray", "Only if >20% young plants show fresh damage, direct registered IRAC 6 / 28 / 5 straight into the funnel.", "Zaidi ya 20% ikiharibika, nyunyiza IRAC 6, 28 au 5 moja kwa moja ndani ya kilele."),
            TreatmentStep(5, "Respect Stover Withholding", "Keep livestock off treated maize plots until exact label withholding period passes.", "Usilishe mifugo mabaki ya mahindi hadi muda wa PHI upite.")
        ),
        remedyChecklist = listOf(
            RemedyChecklistItem("push_pull", "Cultural", "Use Push-Pull (Desmodium + Napier/Brachiaria) borders", "Panda Push-Pull (Desmodium + Napier/Brachiaria)", "Repels moths naturally"),
            RemedyChecklistItem("ash_sand", "Organic", "Fine dry sand or wood ash into young infested whorls", "Mchanga mkavu au majivu kwenye kilele", "Low-cost organic step"),
            RemedyChecklistItem("bt_faw", "Biological", "Bt / Beauveria / neem extract directed into whorl", "Bt, Beauveria au mwarobaini ndani ya kilele", "Safe for natural wasps"),
            RemedyChecklistItem("irac_faw", "Chemical", "Threshold (>20%) IRAC 6 / 28 / 5 / 15 into funnel", "IRAC 6, 28, 5 au 15 uharibifu ukizidi 20%", "Spray morning/evening"),
            RemedyChecklistItem("stover_phi", "Cultural", "Honor livestock forage withholding period", "Zingatia muda kabla ya kulisha mifugo", "Protects dairy/meat")
        )
    ),

    // ── BEANS & LEGUMES ──
    PlantTreatmentProtocol(
        slug = "beans-fly-angular-leaf-spot",
        targetProblem = "Bean Fly, Aphids & Angular Leaf Spot",
        swahiliTitle = "Inzi wa Maharagwe, Vidukari na Madoa ya Majani",
        kind = "pest",
        category = CropHealthCategory.INSECT_PESTS.label,
        affectedCrops = listOf("Beans", "Groundnuts"),
        regionNotes = "Rainy & short-rain smallholder bean belts across East Africa.",
        keySymptoms = "Swollen cracked lower stems with tiny white maggots causing seedling collapse (Bean Fly); black/green aphids on pods; angular dark vein-bounded leaf spots (ALS).",
        culturalAndOrganicControl = "Earth up soil around seedling bases 2 weeks post-emergence so damaged stems re-root; plant early and densely; rotate with maize/cereals; use clean certified seed and neem/soap sprays for mild aphid clusters.",
        recommendedRegisteredClasses = "Bean Fly: certified treated seed where registered (never wash/eat treated seed). ALS fungal protection: Copper oxychloride (M01), Mancozeb (M03), or Azoxystrobin (11) if wet conditions persist.",
        applicationTiming = "Scout seedlings daily from emergence to Week 4; protect leaves before pod filling in wet weather.",
        safetyAndPhiNote = "Handle treated seed with gloves; never feed leftover treated seed to animals or people; observe PHI before picking green pods.",
        referenceSources = "CIAT / KALRO / FAO",
        treatmentSteps = listOf(
            TreatmentStep(1, "Start with Clean Seed & Rotation", "Plant certified bean seed in a field rotated away from beans/legumes for at least 2 seasons.", "Panda mbegu safi zilizothibitishwa kwenye shamba lililozungushwa zao."),
            TreatmentStep(2, "Earth Up at Week 2", "Pull loose moist soil up around young seedling stems during first weeding so damaged stems grow fresh roots.", "Pandishia udongo kwenye mashina machanga wiki ya 2 kusaidia kutoa mizizi mipya."),
            TreatmentStep(3, "Neem / Soap for Early Aphids", "Spray neem oil or mild potassium soap on young aphid clusters before pods become distorted.", "Nyunyiza mafuta ya mwarobaini au sabuni laini dhidi ya vidukari mapema."),
            TreatmentStep(4, "Protect Against Wet ALS", "If angular vein-bounded leaf spots spread in wet weather, apply Copper (M01), Mancozeb (M03), or FRAC 11.", "Madoa yakienea wakati wa mvua, nyunyiza shaba (M01), Mancozeb (M03) au FRAC 11."),
            TreatmentStep(5, "Safe Pod Harvest", "Observe PHI strictly before picking French/green beans or dry threshing.", "Zingatia muda wa PHI kabla ya kuvuna maharagwe mabichi.")
        ),
        remedyChecklist = listOf(
            RemedyChecklistItem("earth_up", "Cultural", "Earth up soil around stems 2 weeks post-emergence", "Pandishia udongo mashinani wiki ya 2", "Saves bean-fly seedlings"),
            RemedyChecklistItem("rotate_bean", "Cultural", "Rotate beans with maize/cereals & use clean seed", "Zungusha maharagwe na nafaka + mbegu safi", "Lowers ALS spores"),
            RemedyChecklistItem("neem_bean", "Organic", "Neem oil or mild soap for early aphid clusters", "Mwarobaini au sabuni laini kwa vidukari", "Protects beneficial ladybirds"),
            RemedyChecklistItem("seed_treat", "Chemical", "Registered certified bean-fly seed dressing (gloves)", "Mbegu zilizotibiwa dhidi ya inzi (vaa glavu)", "Never eat/feed seed"),
            RemedyChecklistItem("als_fung", "Chemical", "Copper (M01) / Mancozeb (M03) / FRAC 11 for ALS", "Shaba (M01), Mancozeb (M03) au FRAC 11", "Respect green-pod PHI")
        )
    )
)
