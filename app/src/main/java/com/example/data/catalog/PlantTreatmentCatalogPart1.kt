package com.example.data.catalog

internal val plantTreatmentProtocolsPart1: List<PlantTreatmentProtocol> = listOf(
    // ── PIXIE TANGERINE / CITRUS ──
    PlantTreatmentProtocol(
        slug = "pixie-citrus-greening-hlb",
        targetProblem = "Citrus Greening (HLB) & Asian Citrus Psyllid",
        swahiliTitle = "Ugonjwa wa Machungwa (HLB) na Psyllid",
        kind = "disease",
        category = CropHealthCategory.VIRAL.label,
        affectedCrops = listOf("Pixie Tangerine (Citrus)", "Oranges", "Lemons"),
        regionNotes = "Makueni, Machakos, Kitui, Embu, Coastal & lower Eastern citrus belts.",
        keySymptoms = "Blotchy asymmetric yellowing across leaf veins, stunted twig dieback, small bitter lopsided green-bottomed fruits.",
        culturalAndOrganicControl = "Plant ONLY certified disease-free grafted seedlings; scout tender flushes weekly; hang yellow sticky traps; apply neem oil (azadirachtin) or potassium soap on young non-bearing flushes; immediately rogue confirmed HLB trees.",
        recommendedRegisteredClasses = "No chemical cure exists for HLB inside the tree. Manage psyllid vectors only with locally registered insecticides rotated across IRAC groups (Acetamiprid/Thiamethoxam on non-blooming flushes, Abamectin, or Horticultural mineral oil).",
        applicationTiming = "Target newly emerging leaf flushes when psyllid nymphs peak; NEVER spray neonicotinoids during bloom.",
        safetyAndPhiNote = "Follow PCPB/national label rates, wear nitrile gloves and mask, protect pollinators, and observe the Pre-Harvest Interval (PHI).",
        referenceSources = "KALRO / FAO / PCPB",
        treatmentSteps = listOf(
            TreatmentStep(1, "Inspect & Confirm", "Check blotchy asymmetric yellowing on opposite sides of the midrib and inspect tender shoots for tilted brown psyllid adults.", "Kagua majani yenye mabaka ya njano yasiyolingana na angalia chipukizi changa kwa wadudu wa psyllid."),
            TreatmentStep(2, "Flag & Isolate", "Mark suspect trees clearly and stop collecting budwood/grafting material from them immediately.", "Weka alama kwenye miti inayoshukiwa na usichukue vipandikizi kutoka kwayo."),
            TreatmentStep(3, "Trap & Organic Suppression", "Hang yellow sticky traps at canopy edge and spray neem oil (azadirachtin) or insecticidal soap on tender flushes.", "Tundika mitego ya njano yenye gundi na nyunyiza mafuta ya mwarobaini au sabuni ya wadudu kwenye chipukizi."),
            TreatmentStep(4, "Targeted Vector Control", "If psyllid counts persist on non-blooming flushes, apply a registered IRAC-rotated vector control product strictly per label.", "Wadudu wakiendelea bila maua, tumia dawa iliyosajiliwa ya kuwadhibiti kwa mzunguko wa IRAC kufuatana na lebo."),
            TreatmentStep(5, "Rogue & Replant Clean", "Remove confirmed severely declining HLB trees (treat vectors first so psyllids do not flee) and replant certified grafted stock.", "Ng'oa miti iliyothibitika kuathirika vibaya na upande miche iliyothibitishwa haina ugonjwa.")
        ),
        remedyChecklist = listOf(
            RemedyChecklistItem("cert_seed", "Cultural", "Source only KEPHIS/certified HLB-free grafted seedlings", "Tumia miche iliyothibitishwa isiyo na HLB pekee", "First defence"),
            RemedyChecklistItem("sticky_trap", "Cultural", "Hang yellow sticky traps to monitor psyllids weekly", "Tundika mitego ya njano kufuatilia wadudu kila wiki", "1–2 traps per block"),
            RemedyChecklistItem("neem", "Organic", "Neem oil (azadirachtin) or potassium soap on young flushes", "Mafuta ya mwarobaini (neem) au sabuni ya potasiamu", "Avoid hot midday sun"),
            RemedyChecklistItem("mineral_oil", "Organic", "Horticultural mineral oil to suffocate nymphs & eggs", "Mafuta ya kilimo kufunika mayai na funza", "Thorough underside spray"),
            RemedyChecklistItem("irac_vector", "Chemical", "Registered vector insecticide rotated across IRAC groups", "Dawa iliyosajiliwa ya wadudu waenezaji (mzunguko IRAC)", "Non-blooming flushes only; check PHI")
        )
    ),
    PlantTreatmentProtocol(
        slug = "pixie-citrus-canker-gummosis",
        targetProblem = "Citrus Canker & Phytophthora Gummosis",
        swahiliTitle = "Kansa ya Machungwa na Kutoka Gundi (Gummosis)",
        kind = "disease",
        category = CropHealthCategory.BACTERIAL.label,
        affectedCrops = listOf("Pixie Tangerine (Citrus)", "Lemons", "Grapefruit"),
        regionNotes = "Rainy mid-altitude orchards, heavy soils, and windy coastal belts.",
        keySymptoms = "Raised corky brown crater lesions with yellow halos on leaves/fruit (canker), or dark wet cracking bark oozing amber gum near the trunk collar (gummosis).",
        culturalAndOrganicControl = "Keep graft union 15 cm above soil; stop splash irrigation on trunks; prune dead twigs in dry weather; sanitize shears with 70% alcohol or bleach between trees; establish windbreaks.",
        recommendedRegisteredClasses = "Copper-based protectants (Copper oxychloride or Copper hydroxide, FRAC M01) for canker suppression; Potassium phosphite (FRAC P07) or Metalaxyl-M (FRAC 4) where registered for Phytophthora.",
        applicationTiming = "Apply copper protectants before/during rainy flushes when fruit is young; treat collar lesions per label guidance.",
        safetyAndPhiNote = "Wear goggles, gloves, and respirator; copper can russet rind in midday heat — spray early morning or late afternoon.",
        referenceSources = "KALRO / CABI PlantwisePlus",
        treatmentSteps = listOf(
            TreatmentStep(1, "Check Collar & Canopy", "Inspect trunk base for wet amber-gum cracks and leaves for raised corky spots with yellow halos.", "Kagua shina la chini kwa mipasuko yenye gundi na majani kwa madoa yaliyoinuka yenye mviringo wa njano."),
            TreatmentStep(2, "Fix Drainage & Splash", "Pull mulch 15 cm back from the trunk collar and divert runoff water away from graft unions.", "Sogeza matandazo sm 15 mbali na shina na hakikisha maji hayasimami kwenye kiungo cha upandikizaji."),
            TreatmentStep(3, "Sanitary Pruning", "In dry weather, prune out cankered twigs and sterilize shears with 70% alcohol/bleach between every tree.", "Wakati wa ukavu, kata matawi yenye ugonjwa na safisha mkasi kwa alkoholi/dawa kati ya mti na mti."),
            TreatmentStep(4, "Preventive Protection", "Spray registered Copper protectant (FRAC M01) before rainy flushes; apply phosphite collar care where registered.", "Nyunyiza dawa ya shaba iliyosajiliwa (FRAC M01) kabla ya mvua na tibu shina kwa phosphite ikisajiliwa."),
            TreatmentStep(5, "Windbreak & Orchard Hygiene", "Establish Grevillea/casuarina windbreaks and remove dropped infected fruit weekly.", "Panda miti ya kuzuia upepo na kusanya matunda yaliyoanguka kila wiki.")
        ),
        remedyChecklist = listOf(
            RemedyChecklistItem("graft_high", "Cultural", "Keep graft union 15 cm above soil and mulch clear of bark", "Weka kiungo cha upandikizaji sm 15 juu ya udongo", "Stops collar rot"),
            RemedyChecklistItem("sanitize", "Cultural", "Disinfect pruning tools between trees (70% alcohol)", "Safisha mikasi ya kukatia kati ya miti", "Blocks bacterial spread"),
            RemedyChecklistItem("windbreak", "Organic", "Windbreaks + compost tea/soil drainage improvement", "Miti ya upepo na uboreshaji wa mifereji ya udongo", "Reduces rain-wind entry"),
            RemedyChecklistItem("copper", "Chemical", "Copper oxychloride / hydroxide protectant (FRAC M01)", "Dawa ya shaba iliyosajiliwa (FRAC M01)", "Spray cool morning/evening"),
            RemedyChecklistItem("phosphite", "Chemical", "Potassium phosphite (FRAC P07) / registered oomycete class", "Potassium phosphite (FRAC P07) kwa gummosis", "Per PCPB label & PHI")
        )
    ),
    PlantTreatmentProtocol(
        slug = "pixie-fcm-aphids-scale",
        targetProblem = "False Codling Moth (FCM), Aphids & Scale",
        swahiliTitle = "Nondo wa Matunda (FCM), Vidukari na Magamba",
        kind = "pest",
        category = CropHealthCategory.INSECT_PESTS.label,
        affectedCrops = listOf("Pixie Tangerine (Citrus)", "Avocados", "Capsicum"),
        regionNotes = "Export & local Pixie orchards in Makueni, Kitui, Machakos, and Kirinyaga.",
        keySymptoms = "Premature orange fruit drop with tiny entry holes and frass (FCM); curled honeydew shoots with black sooty mould (aphids/scale).",
        culturalAndOrganicControl = "Weekly sanitation (bury/solarize ALL fallen fruits deeply); hang FCM pheromone traps (1–2/acre); conserve parasitic wasps; spray mineral oil or neem extracts for young scale crawlers.",
        recommendedRegisteredClasses = "Biological Bt / Granulovirus (CrleGV); selective Spinosad (IRAC 5), Emamectin benzoate (IRAC 6), or Pyriproxyfen (IGR, IRAC 7C) rotated per export MRL rules.",
        applicationTiming = "Spray when pheromone trap counts cross threshold and young scale crawlers emerge — avoid bloom sprays.",
        safetyAndPhiNote = "Verify export Maximum Residue Limits (MRLs) and PHI on the label; protect bees and natural enemies.",
        referenceSources = "ICIPE / KEPHIS / PCPB",
        treatmentSteps = listOf(
            TreatmentStep(1, "Hang Pheromone Traps", "Install FCM delta traps around orchard borders at canopy height and record male moth counts weekly.", "Weka mitego ya harufu (pheromone) mipakani na uhesabu nondo kila wiki."),
            TreatmentStep(2, "Weekly Sanitation", "Collect ALL fallen orange/damaged fruits weekly and bury 60 cm deep or seal in black solarization bags.", "Kusanya matunda yote yaliyoanguka kila wiki na uyafukie kina cha sm 60 au weka kwenye mifuko nyeusi juani."),
            TreatmentStep(3, "Biological / Oil Spray", "Release/protect parasitoids and spray CrleGV/Bt or horticultural mineral oil on young scale crawlers.", "Tumia dawa za kibaiolojia (CrleGV/Bt) au mafuta ya kilimo dhidi ya magamba machanga."),
            TreatmentStep(4, "Targeted Chemical Rotation", "If trap threshold is breached, rotate selective Spinosad (IRAC 5), Emamectin (6), or IGR (7C) per label.", "Idadi ya nondo ikivuka kiwango, pishana kati ya IRAC 5, 6 au 7C kulingana na lebo."),
            TreatmentStep(5, "Pre-Harvest Check", "Stop spraying strictly ahead of packhouse PHI and inspect harvested crates for pinhole damage.", "Acha kunyunyiza kulingana na muda wa PHI kabla ya kuvuna na kagua matunda.")
        ),
        remedyChecklist = listOf(
            RemedyChecklistItem("bury_fruit", "Cultural", "Collect & bury/solarize all fallen fruits weekly", "Kusanya na fukia matunda yaliyoanguka kila wiki", "Breaks moth life cycle"),
            RemedyChecklistItem("pheromone", "Cultural", "Maintain FCM pheromone monitoring traps", "Weka mitego ya pheromone ya FCM", "Record counts weekly"),
            RemedyChecklistItem("crlegv", "Biological", "Biological Granulovirus (CrleGV) / Bt spray", "Dawa ya kibaiolojia CrleGV au Bt", "Bee-friendly"),
            RemedyChecklistItem("oil_neem", "Organic", "Horticultural oil / neem for aphids & scale crawlers", "Mafuta ya kilimo au mwarobaini kwa vidukari/magamba", "Late afternoon spray"),
            RemedyChecklistItem("spinosad_igr", "Chemical", "Registered IRAC 5 / 6 / 7C rotated per MRL rules", "Dawa zilizosajiliwa IRAC 5, 6 au 7C (MRL/PHI)", "Rotate mode of action")
        )
    ),

    // ── COCONUT ──
    PlantTreatmentProtocol(
        slug = "coconut-rhinoceros-beetle",
        targetProblem = "Coconut Rhinoceros Beetle (Oryctes rhinoceros)",
        swahiliTitle = "Mdudu Kifaru wa Mnazi (Rhinoceros Beetle)",
        kind = "pest",
        category = CropHealthCategory.INSECT_PESTS.label,
        affectedCrops = listOf("Coconut", "Oil Palm"),
        regionNotes = "Kenyan & Tanzanian coast (Kilifi, Kwale, Mombasa, Lamu, Tanga, Zanzibar).",
        keySymptoms = "V-shaped geometric notches cut on opened fronds, bore holes at crown base with chewed fibre protruding, damaged young spears.",
        culturalAndOrganicControl = "Clear and compost/destroy rotting palm logs, manure heaps, and stumps; hang aggregation pheromone traps; hook beetles out manually; apply Metarhizium anisopliae biocontrol in breeding heaps.",
        recommendedRegisteredClasses = "For juvenile palm hotspots only, use registered crown-targeted formulations or neem cake mixed with dry sand placed safely in upper leaf axils as guided by coastal extension.",
        applicationTiming = "Inspect palms monthly; refresh pheromone lures and Metarhizium breeding-site applications every 6–8 weeks.",
        safetyAndPhiNote = "Never pour broad-spectrum liquids into tall crowns; protect workers and drinking water; wear gloves and eye protection.",
        referenceSources = "FAO / KALRO Mtwapa / CABI",
        treatmentSteps = listOf(
            TreatmentStep(1, "Spot V-Cut Fronds", "Walk grove monthly looking for V-shaped notched fronds and chewed sawdust fibre around spear bases.", "Kagua minazi kila mwezi kutafuta majani yaliyokatwa umbo la V na nyuzi zilizotafunwa."),
            TreatmentStep(2, "Destroy Breeding Sites", "Remove and chip/compost ALL rotting coconut trunks, stumps, and exposed manure heaps within 200 m.", "Ondoa na kuharibu magogo yaliyooza, visiki na marundo ya samadi ambapo funza huzaliana."),
            TreatmentStep(3, "Trap & Hook Manually", "Set aggregation pheromone traps at grove edges and gently extract visible beetles from young crowns with a hooked wire.", "Weka mitego ya pheromone mipakani na utoe wadudu wanaoonekana kwenye miche changa."),
            TreatmentStep(4, "Biocontrol & Leaf-Axil Neem", "Treat compost/breeding spots with Metarhizium anisopliae fungus and place neem cake + dry sand in young palm leaf axils.", "Tumia kuvu ya Metarhizium kwenye vichaka vya kuzaliana na weka keki ya mwarobaini na mchanga mkavu kwenye majani machanga."),
            TreatmentStep(5, "Extension-Guided Hotspot Care", "Only in severe young-palm outbreaks, apply coastal-extension approved targeted treatments (avoid tall crown runoff).", "Kwenye mashambulizi makali ya minazi midogo pekee, tumia dawa iliyoidhinishwa na wataalamu.")
        ),
        remedyChecklist = listOf(
            RemedyChecklistItem("clear_logs", "Cultural", "Clear rotting palm logs, stumps & exposed manure piles", "Ondoa magogo yaliyooza, visiki na samadi wazi", "Most effective control"),
            RemedyChecklistItem("pheromone_trap", "Cultural", "Install & refresh rhinoceros beetle pheromone traps", "Weka na sasisha mitego ya pheromone", "Refresh every 6–8 weeks"),
            RemedyChecklistItem("metarhizium", "Biological", "Apply Metarhizium anisopliae fungus in breeding sites", "Tumia kuvu ya kibaiolojia Metarhizium", "Targets grubs safely"),
            RemedyChecklistItem("neem_sand", "Organic", "Place neem cake mixed with dry sand in young leaf axils", "Weka keki ya mwarobaini na mchanga kwenye shina la juu", "Deters adult boring"),
            RemedyChecklistItem("registered_spot", "Chemical", "Extension-approved targeted treatment (juvenile palms only)", "Dawa iliyoidhinishwa kwa minazi midogo pekee", "No tall-crown drenching")
        )
    ),
    PlantTreatmentProtocol(
        slug = "coconut-mite-bud-rot",
        targetProblem = "Coconut Eriophyid Mite & Bud Rot (Phytophthora)",
        swahiliTitle = "Utitiri wa Nazi na Kuoza kwa Kichwa (Bud Rot)",
        kind = "disease",
        category = CropHealthCategory.MITES_OTHER_PESTS.label,
        affectedCrops = listOf("Coconut"),
        regionNotes = "Coastal coconut belts during humid rainy seasons & dry-spell mite flares.",
        keySymptoms = "Pale yellow triangular scars turning brown cracked russeted husks (mite); central spear wilting and foul-smelling soft rot inside crown (bud rot).",
        culturalAndOrganicControl = "Improve potassium/boron nutrition and husk mulching; remove dead rotted buds carefully; avoid climbing injuries; spray neem oil + soap emulsion on young 2–4 month button bunches for mild mite pressure.",
        recommendedRegisteredClasses = "Bud Rot: Copper oxychloride (FRAC M01) protectant on adjacent healthy palms or Potassium phosphite (FRAC P07) per label. Mite: Wettable Sulfur (M02), Azadirachtin, or selective Abamectin on young bunches.",
        applicationTiming = "Protect neighbours around bud-rot palms before heavy rains; treat mite on young emerging nut clusters.",
        safetyAndPhiNote = "Use safe climbing harnesses; observe full PPE and PHI before harvesting tender madafu drinking nuts.",
        referenceSources = "KALRO Mtwapa / FAO / CABI",
        treatmentSteps = listOf(
            TreatmentStep(1, "Separate Mite vs Bud Rot", "Check cracked brown husk triangles on nuts (mite) vs wilting foul-smelling central spear leaf (bud rot).", "Tofautisha makovu ya kahawia kwenye nazi (utitiri) na kunyauka/harufu mbaya ya moyo wa mnazi (bud rot)."),
            TreatmentStep(2, "Crown Hygiene & Nutrition", "Trim dead fallen spathes, avoid injuring crowns when climbing, and mulch husk rings with potassium-rich compost.", "Safisha kichwa cha mnazi, epuka kukijeruhi na weka matandazo ya makapi ya nazi."),
            TreatmentStep(3, "Remove Severely Rotted Buds", "For early bud rot, clean diseased tissue and destroy safely away from the grove (burn/bury).", "Kwa bud rot ya mapema, safisha sehemu iliyooza na uifukie au kuichoma mbali."),
            TreatmentStep(4, "Organic Bunch Treatment", "Spray neem oil + potassium soap emulsion or wettable sulfur on young 2–4 month nut bunches for mite control.", "Nyunyiza mafuta ya mwarobaini na sabuni au salfa kwenye vishada vichanga vya miezi 2–4."),
            TreatmentStep(5, "Preventive Copper / Phosphite", "Protect adjacent healthy palms before rains using registered Copper (M01) or Potassium phosphite (P07) per label.", "Kinga minazi yenye afya jirani kabla ya mvua kwa shaba (M01) au phosphite (P07).")
        ),
        remedyChecklist = listOf(
            RemedyChecklistItem("husk_mulch", "Cultural", "Mulch palm basins with husks & feed potassium/boron", "Weka matandazo ya makapi ya nazi na mbolea ya potasiamu", "Boosts husk strength"),
            RemedyChecklistItem("remove_bud", "Cultural", "Safely remove and destroy severely rotted bud tissue", "Ondoa na haribu tishu zilizooza kabisa", "Stops rain spore splash"),
            RemedyChecklistItem("neem_emulsion", "Organic", "Neem oil + mild soap spray on young 2–4 mo bunches", "Mafuta ya mwarobaini na sabuni kwenye nazi changa", "Observe madafu harvest gap"),
            RemedyChecklistItem("sulfur", "Organic", "Wettable sulfur (FRAC M02) for persistent eriophyid mite", "Salfa ya kunyunyiza (M02) dhidi ya utitiri", "Avoid spraying in high heat"),
            RemedyChecklistItem("copper_bud", "Chemical", "Copper oxychloride (M01) or Potassium phosphite (P07)", "Shaba (M01) au Potassium phosphite (P07)", "Preventive on neighbours; PHI")
        )
    ),
    PlantTreatmentProtocol(
        slug = "coconut-lethal-yellowing",
        targetProblem = "Coconut Lethal Yellowing Disease",
        swahiliTitle = "Ugonjwa wa Unjano Hatari wa Mnazi (Lethal Yellowing)",
        kind = "disease",
        category = CropHealthCategory.VIRAL.label,
        affectedCrops = listOf("Coconut"),
        regionNotes = "Eastern & Coastal East African surveillance zones (report suspect palms promptly).",
        keySymptoms = "Sudden drop of all immature nuts, blackened new flower stalks, bright yellowing climbing from lower fronds upward until crown falls ('telephone pole').",
        culturalAndOrganicControl = "Immediate eradication of infected palms to slow spread; replant tolerant dwarf/hybrid selections (Malayan Dwarf crosses); control grassy planthopper-host weeds around groves.",
        recommendedRegisteredClasses = "No cure for smallholder groves — rely on eradication, vector weed management, and resistant replanting. Never apply unregulated antibiotic trunk injections.",
        applicationTiming = "Act immediately upon confirmed diagnosis and alert county plant-health extension officers.",
        safetyAndPhiNote = "Do NOT inject unregulated antibiotics into food/madafu palms; consult plant health authorities first.",
        referenceSources = "FAO / CABI PlantwisePlus / KEPHIS",
        treatmentSteps = listOf(
            TreatmentStep(1, "Verify Early Warning Signs", "Check for sudden mass drop of nuts of all sizes plus blackened unopened flower spathes.", "Angalia kuanguka ghafla kwa nazi za ukubwa wote na maua mapya kugeuka meusi."),
            TreatmentStep(2, "Report to Extension", "Alert county agricultural officer / KEPHIS / KALRO immediately to confirm phytoplasma surveillance.", "Taarifu afisa kilimo wa kaunti au KEPHIS mara moja kwa uthibitisho."),
            TreatmentStep(3, "Clear Grassy Vector Weeds", "Keep understorey grasses trimmed around healthy palms to reduce planthopper shelters.", "Punguza magugu marefu ya nyasi kuzunguka minazi yenye afya."),
            TreatmentStep(4, "Remove Dead/Infected Palms", "Fell and safely dispose of confirmed dying palms promptly so spread to nearby groves slows.", "Kata na ondoa minazi iliyothibitika kufa ili kuzuia kuenea kwa majirani."),
            TreatmentStep(5, "Replant Tolerant Hybrids", "Replant certified Malayan Dwarf / hybrid tolerant seedlings instead of susceptible tall lines.", "Panda upya miche chotara au ya kimo kifupi inayostahimili ugonjwa.")
        ),
        remedyChecklist = listOf(
            RemedyChecklistItem("report_ext", "Cultural", "Report suspect black-spathe / mass nut drop to extension", "Taarifu afisa kilimo mara moja kuhusu dalili", "Protects whole village"),
            RemedyChecklistItem("weed_control", "Cultural", "Clear grassy planthopper-host weeds around grove", "Punguza magugu ya nyasi zinazoficha wadudu", "Reduces vector habitat"),
            RemedyChecklistItem("rogue_palm", "Cultural", "Fell & destroy confirmed infected palms safely", "Ondoa minazi iliyothibitika kuambukizwa", "Slows local spread"),
            RemedyChecklistItem("resistant_dwarf", "Organic", "Replant tolerant Dwarf/Hybrid coconut cultivars", "Panda aina zinazostahimili (Dwarf/Hybrid)", "Long-term resilience"),
            RemedyChecklistItem("no_antibiotic", "Chemical", "No unregulated antibiotics — follow national regulator advice", "Usidunge dawa za antibiotiki bila kibali cha serikali", "Food safety mandatory")
        )
    ),

    // ── PAWPAW / PAPAYA ──
    PlantTreatmentProtocol(
        slug = "pawpaw-ringspot-virus",
        targetProblem = "Papaya Ringspot Virus (PRSV) & Aphid Vectors",
        swahiliTitle = "Virusi ya Miviringo ya Papai (PRSV) na Vidukari",
        kind = "disease",
        category = CropHealthCategory.VIRAL.label,
        affectedCrops = listOf("Pawpaw (Papaya)"),
        regionNotes = "Widespread across Eastern, Rift Valley, Coastal & Nyanza pawpaw farms.",
        keySymptoms = "Mosaic yellow-green mottling and shoe-string leaves, dark oily streaks on stems/petioles, dark green concentric rings on fruit skins.",
        culturalAndOrganicControl = "Raise seedlings under 40-mesh insect netting; plant maize/sorghum barrier rows to intercept flying aphids; use reflective silver mulch and neem/potassium soap sprays; uproot infected plants immediately.",
        recommendedRegisteredClasses = "No chemical cures PRSV inside the plant. Protect young virus-free seedlings by rotating soft aphid controls (mineral oil, Azadirachtin, or selective Flonicamid/Acetamiprid per label). Avoid broad pyrethroids.",
        applicationTiming = "Protect seedlings intensively from nursery through first 5 months before flowering.",
        safetyAndPhiNote = "Stop foliar sprays before bees work open flowers; wash tools and hands with milk/soap solution.",
        referenceSources = "FAO / KALRO / CABI",
        treatmentSteps = listOf(
            TreatmentStep(1, "Screen Early in Nursery", "Inspect seedlings daily under 40-mesh insect netting; discard any mottled or distorted plants before transplanting.", "Kagua miche chini ya chandarua laini (40-mesh) na utupe iliyo na mabaka kabla ya kupandikiza."),
            TreatmentStep(2, "Build Barrier Rows", "Plant 2–3 border rows of maize or sorghum 2 weeks before pawpaw transplanting to intercept aphid landings.", "Panda mistari ya mahindi au mtama pembeni kuzuia vidukari wanaoruka."),
            TreatmentStep(3, "Rogue Infected Trees", "Uproot and bury/burn plants showing oily stem streaks or fruit rings immediately — never leave regenerating stubs.", "Ng'oa na haribu miti yenye mistari ya mafuta kwenye shina au miviringo kwenye matunda mara moja."),
            TreatmentStep(4, "Soft Aphid Control", "Apply neem oil / potassium soap or reflective mulch on young trees to deter aphid probing.", "Tumia mafuta ya mwarobaini au sabuni laini na matandazo yanayoakisi mwanga kufukuza vidukari."),
            TreatmentStep(5, "Selective Vector Rotation", "If aphid pressure surges pre-bloom, rotate registered selective aphicides (avoid harsh pyrethroids).", "Vidukari wakiongezeka kabla ya maua, pishana dawa laini zilizosajiliwa (epuka pyrethroids kali).")
        ),
        remedyChecklist = listOf(
            RemedyChecklistItem("net_nursery", "Cultural", "Raise seedlings under 40-mesh insect-proof netting", "Lea miche chini ya chandarua cha kuzuia wadudu", "Best viral prevention"),
            RemedyChecklistItem("barrier_crop", "Cultural", "Plant maize/sorghum aphid-barrier border rows", "Panda mistari ya mahindi/mtama pembeni mwa shamba", "Intercepts winged aphids"),
            RemedyChecklistItem("rogue_prsv", "Cultural", "Uproot & destroy PRSV-symptomatic plants promptly", "Ng'oa na choma miti iliyoathirika na PRSV", "No cure once infected"),
            RemedyChecklistItem("neem_soap", "Organic", "Neem oil (azadirachtin) or potassium soap on young trees", "Mwarobaini au sabuni laini kwa vidukari", "Spray late afternoon"),
            RemedyChecklistItem("selective_aphid", "Chemical", "Registered selective aphicide (pre-bloom only)", "Dawa teule ya vidukari (kabla ya maua pekee)", "Protect pollinating bees")
        )
    ),
    PlantTreatmentProtocol(
        slug = "pawpaw-anthracnose-powdery-mildew",
        targetProblem = "Papaya Anthracnose & Powdery Mildew",
        swahiliTitle = "Kuoza kwa Matunda (Anthracnose) na Ukungu Mweupe",
        kind = "disease",
        category = CropHealthCategory.FUNGAL.label,
        affectedCrops = listOf("Pawpaw (Papaya)", "Mangoes", "Avocados"),
        regionNotes = "High-humidity coastal & rainy highland-transition zones during fruit ripening.",
        keySymptoms = "Sunken circular water-soaked spots with pinkish-orange spore rings on ripening fruit (anthracnose); powdery white patches under leaves (mildew).",
        culturalAndOrganicControl = "Space plants 2.5 m apart for airflow; strip yellowing lower leaves and bury dropped fruits; avoid fruit bruising; dilute potassium bicarbonate or wettable sulfur helps early powdery mildew.",
        recommendedRegisteredClasses = "Rotate FRAC fungicides: Copper oxychloride / Mancozeb (M01/M03), Azoxystrobin (11), or Difenoconazole/Tebuconazole (3) for anthracnose; Wettable Sulfur (M02) for powdery mildew.",
        applicationTiming = "Apply protectively before/during rainy periods as fruit sets; alternate FRAC groups to prevent resistance.",
        safetyAndPhiNote = "Strictly honor Pre-Harvest Intervals (pawpaw is eaten fresh); wear full PPE.",
        referenceSources = "FAO / PCPB / KALRO",
        treatmentSteps = listOf(
            TreatmentStep(1, "Improve Airflow", "Maintain 2.5 m spacing and remove dead yellowing lower leaf stalks (never rip green leaves).", "Weka nafasi ya mita 2.5 na ondoa majani ya chini yaliyokauka kwa hewa kupita."),
            TreatmentStep(2, "Orchard Floor Cleanup", "Gather all spotted fallen fruits weekly and bury 50 cm deep to drop spore loads.", "Kusanya matunda yote yenye madoa yaliyoanguka na uyafukie chini."),
            TreatmentStep(3, "Organic Early Suppression", "Apply dilute potassium bicarbonate or wettable sulfur (M02) at first sign of powdery mildew.", "Tumia potassium bicarbonate au salfa ya kunyunyiza ukungu mweupe unapoanza."),
            TreatmentStep(4, "Rotate Registered Fungicides", "In heavy rains, alternate protective FRAC M01/M03 with systemic FRAC 3 or 11 strictly per label.", "Wakati wa mvua nyingi, pishana kati ya FRAC M01/M03 na FRAC 3 au 11 kwa lebo."),
            TreatmentStep(5, "Gentle Dry Harvest", "Harvest dry fruit avoiding bruises and latex stains; observe exact PHI before sale.", "Vuna matunda yakiwa makavu bila kuchubua na zingatia muda wa PHI.")
        ),
        remedyChecklist = listOf(
            RemedyChecklistItem("spacing", "Cultural", "Remove decaying lower leaves & bury fallen infected fruit", "Ondoa majani yaliyokauka na fukia matunda yaliyoanguka", "Cuts fungal spores"),
            RemedyChecklistItem("gentle_pick", "Cultural", "Handle fruit gently & avoid wet-harvest bruising", "Vuna kwa uangalifu bila kuchubua matunda", "Prevents post-harvest rot"),
            RemedyChecklistItem("bicarb_sulfur", "Organic", "Potassium bicarbonate or wettable sulfur (M02)", "Potassium bicarbonate au salfa ya maji (M02)", "Early mildew suppression"),
            RemedyChecklistItem("copper_manc", "Chemical", "Copper oxychloride (M01) or Mancozeb (M03) protectant", "Shaba (M01) au Mancozeb (M03) ya kinga", "Before rainy flushes"),
            RemedyChecklistItem("frac_rotate", "Chemical", "Rotate Azoxystrobin (11) or Triazole (3) — honor PHI", "Pishana Azoxystrobin (11) na Triazole (3) — PHI", "Prevent resistance")
        )
    ),
    PlantTreatmentProtocol(
        slug = "pawpaw-mealybug",
        targetProblem = "Papaya Mealybug (Paracoccus marginatus)",
        swahiliTitle = "Vidudu Vyeupe vya Papai (Mealybug)",
        kind = "pest",
        category = CropHealthCategory.INSECT_PESTS.label,
        affectedCrops = listOf("Pawpaw (Papaya)", "Cassava", "Mangoes"),
        regionNotes = "Hot coastal & eastern lowlands (Kilifi, Kwale, Machakos, Makueni, Tana River).",
        keySymptoms = "Thick white cottony waxy clusters on leaf undersides, shoots, and fruits, plus sticky honeydew and black sooty mould.",
        culturalAndOrganicControl = "Prune and bag/burn heavily infested shoots early; apply grease/tanglefoot trunk bands to block tending ants so parasitoid wasps thrive; spray soapy water + neem + horticultural oil to break wax.",
        recommendedRegisteredClasses = "Biological parasitoid (Acerophagus papayae) is gold standard. For localized heavy hotspots only, use registered IGRs (Buprofezin, IRAC 16), Spirotetramat (23), or Acetamiprid + oil.",
        applicationTiming = "Spray late afternoon when beneficial wasp activity slows; repeat only if live crawlers remain.",
        safetyAndPhiNote = "Avoid broad-spectrum organophosphates/pyrethroids that kill parasitoid wasps and worsen outbreaks.",
        referenceSources = "ICIPE / KEPHIS / CABI",
        treatmentSteps = listOf(
            TreatmentStep(1, "Identify White Cottony Clusters", "Inspect leaf undersides, young growing tips, and fruit stems for sticky white waxy clumps and black ants.", "Kagua chini ya majani na vikonyo kwa makundi meupe ya pamba na siafu."),
            TreatmentStep(2, "Block Tending Ants", "Wrap protective trunk bands (with sticky grease barrier) so ants stop protecting mealybugs from wasps.", "Weka ukanda wa grisi kuzunguka shina kuzuia siafu kulinda vidudu hivi."),
            TreatmentStep(3, "Prune Hotspots & Bag", "Cut off heavily smothered leaves/shoots directly into sealed bags and destroy away from plot.", "Kata majani yaliyojaa kabisa na uyaweke kwenye mfuko mkali kuyaharibu."),
            TreatmentStep(4, "Oil + Soap / Biocontrol", "Drench waxy colonies with potassium soap + neem/horticultural oil; preserve Acerophagus papayae wasps.", "Nyunyiza mchanganyiko wa sabuni, mwarobaini na mafuta ya kilimo; linda nyigu rafiki."),
            TreatmentStep(5, "Targeted Spot Chemical Only", "If hotspots persist, spot-spray registered IGR (IRAC 16) or IRAC 23 — avoid blanket broad sprays.", "Kwenye sehemu sugu pekee, tumia IGR (IRAC 16) au IRAC 23 kufuatana na lebo.")
        ),
        remedyChecklist = listOf(
            RemedyChecklistItem("ant_band", "Cultural", "Band trunks to stop ants protecting mealybugs", "Weka ukanda wa kuzuia siafu kwenye shina", "Helps natural wasps"),
            RemedyChecklistItem("bag_prune", "Cultural", "Prune & seal heavily infested shoots in bags", "Kata na fukia matawi yaliyojaa vidudu", "Stops wind spread"),
            RemedyChecklistItem("parasitoid", "Biological", "Conserve / request Acerophagus papayae parasitoid wasps", "Hifadhi nyigu rafiki (Acerophagus papayae)", "Gold standard control"),
            RemedyChecklistItem("neem_oil_soap", "Organic", "Potassium soap + neem oil + horticultural oil spray", "Sabuni ya potasiamu + mwarobaini + mafuta", "Dissolves waxy shield"),
            RemedyChecklistItem("igr_spot", "Chemical", "Spot-spray registered IGR (IRAC 16) or Spirotetramat (23)", "Nyunyiza kwa ulengaji IRAC 16 au 23", "Skip harsh pyrethroids")
        )
    ),

    // ── AVOCADOS & MANGOES ──
    PlantTreatmentProtocol(
        slug = "fruit-flies-mango-avocado",
        targetProblem = "Fruit Flies (Bactrocera dorsalis) & Anthracnose",
        swahiliTitle = "Inzi wa Matunda na Anthracnose (Embe & Parachichi)",
        kind = "pest",
        category = CropHealthCategory.INSECT_PESTS.label,
        affectedCrops = listOf("Mangoes", "Avocados", "Watermelons", "Passion Fruits"),
        regionNotes = "Major East African export orchards (Makueni, Machakos, Meru, Murang'a, Coast).",
        keySymptoms = "Sap-oozing sting punctures with creamy maggots inside prematurely rotted fruit (fruit fly); black tear-stain spots on ripening skin (anthracnose).",
        culturalAndOrganicControl = "Collect and bury fallen fruits 60 cm deep or seal in black solarization bags; hang Methyl Eugenol / Cue-Lure traps; use protein bait stations; prune canopy for sun & airflow.",
        recommendedRegisteredClasses = "Fruit fly bait: Spinosad + protein bait (IRAC 5) as spot sprays on lower foliage (never cover-spray fruit). Anthracnose: Copper oxychloride (M01) or Azoxystrobin (11) per export compliance.",
        applicationTiming = "Deploy traps 4 weeks before colour break; spot-spray bait on shaded lower branches after rain stops.",
        safetyAndPhiNote = "Follow export packhouse PHI & MRL rules; never spray open flowering canopies during bee activity.",
        referenceSources = "ICIPE / KEPHIS / PCPB",
        treatmentSteps = listOf(
            TreatmentStep(1, "Start Early Trapping", "Hang Methyl Eugenol / Cue-Lure traps (4–8/ha) 4 weeks before fruit colour break.", "Tundika mitego ya harufu (Methyl Eugenol) wiki 4 kabla matunda kuanza kuiva."),
            TreatmentStep(2, "Field Sanitation (Augmentoria)", "Pick up fallen fruit twice weekly and bury 60 cm deep or seal in black solarization bags/augmentoria.", "Kusanya matunda yaliyoanguka mara mbili kwa wiki na ufukie sm 60 au weka kwenye mifuko nyeusi."),
            TreatmentStep(3, "Spot-Spray Protein Bait", "Apply Spinosad + protein bait (IRAC 5) in small shaded spots on lower foliage — NOT across all fruit.", "Nyunyiza chambo cha protini na Spinosad (IRAC 5) kwenye matawi ya chini yenye kivuli."),
            TreatmentStep(4, "Anthracnose Protection", "Prune interior branches and protect flowering/young fruit with Copper (M01) or Azoxystrobin (11) before rains.", "Pogoa matawi ya ndani na kinga matunda machanga kwa shaba (M01) au Azoxystrobin (11)."),
            TreatmentStep(5, "Export PHI Compliance", "Record spray dates in orchard log and obey packhouse MRL/PHI intervals before picking.", "Andika tarehe za kunyunyiza na zingatia muda wa PHI kabla ya kuvuna.")
        ),
        remedyChecklist = listOf(
            RemedyChecklistItem("traps", "Cultural", "Deploy Methyl Eugenol / Cue-Lure fruit fly traps", "Weka mitego ya inzi wa matunda (Methyl Eugenol)", "4 wks pre-ripening"),
            RemedyChecklistItem("solarize", "Cultural", "Bury fallen fruits 60 cm or seal in solarization bags", "Fukia matunda yaliyoanguka au weka kwenye mfuko mweusi", "Kills developing maggots"),
            RemedyChecklistItem("bait_bio", "Biological", "Spinosad + protein bait spot sprays (IRAC 5)", "Chambo cha protini + Spinosad (IRAC 5)", "Low impact on bees"),
            RemedyChecklistItem("canopy_prune", "Organic", "Prune canopy for sunlight + harvest dry fruit", "Pogoa miti kwa mwanga na hewa", "Lowers anthracnose risk"),
            RemedyChecklistItem("copper_anth", "Chemical", "Copper (M01) or Azoxystrobin (11) for anthracnose", "Shaba (M01) au Azoxystrobin (11) kwa anthracnose", "Export MRL/PHI required")
        )
    ),
    PlantTreatmentProtocol(
        slug = "avocado-root-rot-fcm",
        targetProblem = "Avocado Root Rot (Phytophthora) & FCM",
        swahiliTitle = "Kuoza kwa Mizizi ya Parachichi (Phytophthora)",
        kind = "disease",
        category = CropHealthCategory.FUNGAL.label,
        affectedCrops = listOf("Avocados"),
        regionNotes = "Highland & central Hass/Fuerte orchards (Murang'a, Nyeri, Kiambu, Meru, Nakuru, Eldoret).",
        keySymptoms = "Sparse pale yellowing canopy, small drooping leaves, bare upper twig tips, brittle blackened feeder roots (root rot); premature fruit scars/entry holes (FCM).",
        culturalAndOrganicControl = "Plant grafted trees on raised mounds with excellent drainage; keep thick 10 cm coarse woodchip/grass mulch (15 cm off trunk) to boost beneficial Trichoderma; add gypsum/calcium compost.",
        recommendedRegisteredClasses = "Registered Potassium phosphite (FRAC P07) trunk/foliar programs per export advisor; Metalaxyl-M (FRAC 4) only where approved for nurseries/severe soils. Rotate with export-approved FCM traps/CrleGV.",
        applicationTiming = "Treat preventively at onset of long/short rains; never apply when soil is parched.",
        safetyAndPhiNote = "Follow KEPHIS/export packhouse approved active list and PHI strictly; wear PPE.",
        referenceSources = "KALRO / KEPHIS / World Avocado Org",
        treatmentSteps = listOf(
            TreatmentStep(1, "Diagnose Root vs Drought", "Dig shallow feeder roots under canopy drip line: healthy roots are cream-white; Phytophthora roots are black and brittle.", "Kagua mizizi midogo: mizizi mizima ni myeupe; yenye ugonjwa ni myeusi na kuvunjika kirahisi."),
            TreatmentStep(2, "Fix Waterlogging", "Cut diversion trenches above sloping rows and avoid ponding around trunks.", "Chimba mifereji ya kutoa maji yaliyotuama karibu na mashina."),
            TreatmentStep(3, "Mulch & Calcium Boost", "Apply 10 cm coarse mulch (15 cm clear of bark) and gypsum/compost to feed antagonistic soil microbes.", "Weka matandazo manene (mbali na gome) na jasi/mboji kulinda mizizi."),
            TreatmentStep(4, "Phosphite Protection", "Follow registered Potassium phosphite (FRAC P07) preventive schedule around rainy flushes.", "Tumia Potassium phosphite (FRAC P07) kwa kinga kufuatana na ushauri na lebo."),
            TreatmentStep(5, "Monitor FCM & Hygiene", "Pair root health with weekly fallen-fruit removal and FCM pheromone traps.", "Oanisha afya ya mizizi na ukusanyaji matunda pamoja na mitego ya FCM.")
        ),
        remedyChecklist = listOf(
            RemedyChecklistItem("drainage", "Cultural", "Divert runoff & plant new trees on raised mounds", "Tengeneza mifereji na panda kwenye matuta", "Essential root protection"),
            RemedyChecklistItem("mulch_gypsum", "Organic", "Coarse organic mulch (off trunk) + gypsum compost", "Matandazo mazuri + jasi (gypsum) na mboji", "Feeds beneficial microbes"),
            RemedyChecklistItem("trichoderma", "Biological", "Beneficial Trichoderma soil inoculant around root zone", "Kuvu rafiki ya Trichoderma kwenye udongo", "Suppresses Phytophthora"),
            RemedyChecklistItem("phosphite_avo", "Chemical", "Potassium phosphite (FRAC P07) per registered label", "Potassium phosphite (FRAC P07) kwa lebo", "Export packhouse approved"),
            RemedyChecklistItem("fcm_clean", "Cultural", "Weekly fallen-fruit cleanup & FCM pheromone trap check", "Kusanya matunda yaliyoanguka na kagua mitego ya FCM", "Protects Hass export grade")
        )
    ),

    // ── BANANAS ──
    PlantTreatmentProtocol(
        slug = "banana-weevil-sigatoka",
        targetProblem = "Black Sigatoka & Banana Weevil",
        swahiliTitle = "Sigatoka Nyeusi na Fukunyuku wa Mgomba",
        kind = "disease",
        category = CropHealthCategory.FUNGAL.label,
        affectedCrops = listOf("Bananas"),
        regionNotes = "Meru, Kirinyaga, Murang'a, Kisii, Western, Lake Basin & Coastal banana mats.",
        keySymptoms = "Dark reddish streaks turning grey-centred dry leaf blotches reducing bunch weight (Sigatoka); yellowing weak mats with tunnelled corms toppling in wind (weevil).",
        culturalAndOrganicControl = "Plant certified tissue-culture plantlets; split and dry harvested pseudostems away from mats; lay split-pseudostem weevil traps; trim heavily spotted dead leaves to cut spores.",
        recommendedRegisteredClasses = "Severe commercial Sigatoka: rotate Mancozeb/Chlorothalonil (M03/M05) with Azoxystrobin (11) or Propiconazole (3) + mineral oil. Weevil: neem cake around mat base or Beauveria bassiana.",
        applicationTiming = "De-leaf and sanitize mats monthly; spray fungicides only in heavy wet seasons if economically justified.",
        safetyAndPhiNote = "Avoid unnecessary sprays on backyard cooking mats; protect workers from overhead drift.",
        referenceSources = "Bioversity / KALRO / FAO",
        treatmentSteps = listOf(
            TreatmentStep(1, "Inspect Leaves & Corms", "Check for dry grey-centred Sigatoka leaf spots and tunnelled weakened pseudostem bases.", "Kagua majani yenye madoa ya kijivu na shina la chini lililotobolewa."),
            TreatmentStep(2, "Monthly De-Leafing", "Cut off severely spotted/hanging dead leaves and place them face-down between rows to slow spores.", "Ondoa majani yaliyokauka yenye madoa kila mwezi kupunguza fangasi."),
            TreatmentStep(3, "Split-Stem Weevil Traps", "Chop harvested stems cleanly and place split pseudostem trap pieces near mats; collect and destroy beetles every 3 days.", "Pasua vigogo vilivyovunwa kama mitego ya fukunyuku na uwaondoe kila siku 3."),
            TreatmentStep(4, "Neem Cake & Biocontrol", "Apply neem cake around mat bases and use Beauveria bassiana biocontrol traps for weevil reduction.", "Weka keki ya mwarobaini kuzunguka shina na tumia Beauveria bassiana."),
            TreatmentStep(5, "Commercial Fungicide Rotation", "In heavy wet-season commercial blocks, rotate FRAC M03/M05 with FRAC 3 or 11 + mineral oil per label.", "Kwa mashamba makubwa msimu wa mvua, pishana FRAC M03/M05 na FRAC 3 au 11.")
        ),
        remedyChecklist = listOf(
            RemedyChecklistItem("tc_clean", "Cultural", "Plant certified tissue-culture banana plantlets", "Panda miche safi ya maabara (tissue culture)", "Starts weevil-free"),
            RemedyChecklistItem("deleaf", "Cultural", "Trim heavily spotted dead leaves monthly", "Ondoa majani yenye madoa makali kila mwezi", "Lowers spore pressure"),
            RemedyChecklistItem("stem_trap", "Cultural", "Split-pseudostem weevil traps checked every 3 days", "Mitego ya vipande vya mgomba kila siku 3", "Low-cost field trap"),
            RemedyChecklistItem("neem_beauv", "Biological", "Neem cake or Beauveria bassiana at mat base", "Keki ya mwarobaini au Beauveria bassiana", "Safe organic option"),
            RemedyChecklistItem("sigatoka_frac", "Chemical", "Rotate M03/M05 + Azoxystrobin (11) / Propiconazole (3)", "Pishana M03/M05 na FRAC 11 au 3", "Commercial wet outbreaks")
        )
    ),
    PlantTreatmentProtocol(
        slug = "banana-bxw-panama",
        targetProblem = "Banana Xanthomonas Wilt (BXW) & Panama Wilt",
        swahiliTitle = "Mnyauko wa Bakteria (BXW) na Panama ya Mgomba",
        kind = "disease",
        category = CropHealthCategory.BACTERIAL.label,
        affectedCrops = listOf("Bananas"),
        regionNotes = "High-alert bacterial wilt zone across Western Kenya, Nyanza, Uganda & Rwanda.",
        keySymptoms = "Yellow-orange bacterial ooze from cut stems, premature ripening/discoloured fruit pulp, wilting male bud (BXW); bright yellow skirt of splitting lower leaves (Panama/Fusarium).",
        culturalAndOrganicControl = "Break off male buds EARLY with a forked wooden stick (never a knife!) right after the last hand forms; flame-sterilize or bleach-dip cutting tools between EVERY mat; remove and bury/burn entire infected mats.",
        recommendedRegisteredClasses = "NO chemical cures BXW or Panama wilt once inside the corm. Strict tool disinfection, early male-bud removal, quarantine, and clean planting material are the only effective controls.",
        applicationTiming = "Snap off male buds immediately as the last fruit hand sets; sanitize tools between every single mat.",
        safetyAndPhiNote = "Report suspected BXW clusters to county extension officers immediately to protect neighbouring farms.",
        referenceSources = "IITA / Bioversity / KALRO / FAO",
        treatmentSteps = listOf(
            TreatmentStep(1, "Identify Early Warning", "Look for drooping grey-yellow male buds, premature yellowing fingers, and yellow-cream ooze on cut stalks.", "Kagua maua ya kiume yaliyonyauka, ndizi kuiva mapema na majimaji ya njano yakitoka ukikata."),
            TreatmentStep(2, "Remove Male Bud (No Knife!)", "Break off male flower buds using a forked wooden stick right after the last hand forms — stops insect transmission.", "Vunja ua la kiume kwa fimbo yenye panda (si kisu!) mara mkono wa mwisho ukitengenezwa."),
            TreatmentStep(3, "Sterilize Tools Every Mat", "Dip pangas/knives in household bleach (1:4 water) or pass blade over flame for 30 sec between EVERY mat.", "Tumbukiza panga/kisu kwenye dawa ya jiki (1:4) au choma motoni kati ya kila shina."),
            TreatmentStep(4, "Remove Entire Infected Mat", "Cut down and chop up infected stems/corms deeply inside the plot (do not drag past healthy mats) or bury/burn.", "Kata na fukia au choma shina lote lililoathirika bila kuliburuta karibu na migomba mizima."),
            TreatmentStep(5, "Quarantine & Clean Replant", "Fallow the infected hole 6–12 months and replant only certified clean tissue-culture plantlets.", "Acha shimo miezi 6–12 kabla ya kupanda miche mipya safi ya maabara.")
        ),
        remedyChecklist = listOf(
            RemedyChecklistItem("fork_stick", "Cultural", "Snap off male buds early with a forked stick (no knife)", "Vunja ua la kiume kwa fimbo yenye panda (si kisu)", "Stops bee transmission"),
            RemedyChecklistItem("bleach_tools", "Cultural", "Bleach (1:4) or flame-sterilize tools between EVERY mat", "Safisha visu kwa jiki au moto kati ya kila mgomba", "Stops sap spread"),
            RemedyChecklistItem("destroy_mat", "Cultural", "Chop & bury/burn infected mats in place promptly", "Kata na fukia/choma shina lililoathirika papo hapo", "Alert neighbours"),
            RemedyChecklistItem("fallow", "Organic", "Fallow infected pit 6–12 mo & boost soil organic matter", "Acha shimo miezi 6–12 na ongeza mboji", "Reduces inoculum"),
            RemedyChecklistItem("no_chem_bxw", "Chemical", "No chemical cure — disinfect tools & use clean TC seed", "Hakuna dawa ya kutibu — tumia usafi na miche safi", "Avoid wasted spend")
        )
    )
)
