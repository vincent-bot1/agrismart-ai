package com.example.data.catalog

data class QuizQuestion(
    val question: String,
    val options: List<String>,
    val correctIndex: Int,
    val explanation: String
)

data class AcademyLesson(
    val id: String,
    val trackName: String,
    val title: String,
    val durationMinutes: Int,
    val objectives: List<String>,
    val explanation: String,
    val practicalExample: String,
    val steps: List<String>,
    val commonMistakes: List<String>,
    val keyTakeaways: List<String>,
    val quiz: List<QuizQuestion>,
    val level: String = "Beginner",
    val sourceCitation: String = "KALRO / FAO Agricultural Extension",
    val swahiliSummary: String = "Muhtasari wa Kiswahili: Fuata mbinu bora za kilimo endelevu, upimaji wa udongo, na utunzaji wa kumbukumbu za shamba."
)

object AcademyCatalog {
    val allLessons: List<AcademyLesson> = listOf(
        AcademyLesson(
            id = "beginner_farming",
            trackName = "Beginner Farming",
            title = "Starting Your Shamba: Site Assessment & First-Season Plan",
            durationMinutes = 8,
            objectives = listOf(
                "Evaluate sunlight, slope, water access, and soil drainage before planting",
                "Match your first crop or livestock enterprise to budget and market demand",
                "Keep basic daily farm records from week one"
            ),
            explanation = "Successful farming begins before a single seed enters the soil. Assessing water reliability, slope erosion risk, and nearby buyers prevents expensive trial-and-error losses in your first season.",
            practicalExample = "A new 1-acre farmer near Nakuru starts with fast-maturing Rosecoco beans and 0.25 acre of Sukuma Wiki near a water tank rather than planting 1 acre of risky export crops before testing labour and buyers.",
            steps = listOf(
                "Walk the land after rain to spot standing water or erosion gullies.",
                "Collect a composite topsoil sample from 10 spots (0–20 cm) for lab testing.",
                "Select 1–2 crops suited to your altitude and buyer demand.",
                "Write a simple input budget with a 15% emergency reserve."
            ),
            commonMistakes = listOf("Spending all capital on seed with zero budget for weeding or transport", "Planting without checking water availability"),
            keyTakeaways = listOf("Start small and measurable", "Soil testing saves fertilizer money", "Identify buyers before harvest"),
            quiz = listOf(
                QuizQuestion(
                    "What is the best time to inspect a new plot for drainage issues?",
                    listOf("During the driest week of the year", "After a rainfall event", "After harvesting"),
                    1,
                    "Observing the land after rain reveals puddles, runoff channels, and waterlogging risks."
                ),
                QuizQuestion(
                    "Why keep a 15% budget reserve in your first season?",
                    listOf("To buy extra decorative fencing", "To cover unexpected weeding, pest scouting, or weather delays", "It is required by banks"),
                    1,
                    "Unexpected weather or pest pressure requires timely response without stalling field care."
                )
            )
        ),
        AcademyLesson(
            id = "advanced_crop_production",
            trackName = "Advanced Crop Production",
            title = "Crop Rotation, Intercropping & Precision Plant Density",
            durationMinutes = 10,
            objectives = listOf(
                "Design a 3-season rotation across cereals, legumes, and root/solanaceous crops",
                "Use intercropping to maximize land equivalent ratio and soil cover"
            ),
            explanation = "Growing the same crop family continuously on one plot depletes specific nutrients and builds up soil-borne pests like nematodes and bacterial wilt. Planned rotation breaks pest life cycles naturally.",
            practicalExample = "Season 1: Maize + Beans strip intercrop -> Season 2: Potatoes or Tomatoes (non-legume) -> Season 3: Onions or Cabbages -> return to Maize.",
            steps = listOf(
                "Divide your shamba into 3 or 4 clearly labelled blocks.",
                "Never follow Tomatoes with Potatoes or Capsicum (same Solanaceae family).",
                "Include a nitrogen-fixing legume every 2–3 seasons.",
                "Measure row spacing with a marked planting rope for uniform light and airflow."
            ),
            commonMistakes = listOf("Rotating cabbage with kale (both are Brassicas sharing black rot and clubroot)", "Crowding plants too tightly"),
            keyTakeaways = listOf("Rotate by plant family, not just crop name", "Uniform spacing lifts marketable grade"),
            quiz = listOf(
                QuizQuestion(
                    "Which crop should NOT immediately follow tomatoes on the same bed?",
                    listOf("Beans", "Potatoes", "Onions"),
                    1,
                    "Tomatoes and potatoes are both Solanaceae and share blight and bacterial wilt."
                )
            )
        ),
        AcademyLesson(
            id = "livestock_management",
            trackName = "Livestock Management",
            title = "Biosecurity, Housing Comfort & Daily Stock Observation",
            durationMinutes = 9,
            objectives = listOf(
                "Spot early warning signs of illness via feed, water, and posture checks",
                "Implement practical farm-gate biosecurity"
            ),
            explanation = "Prevention is far cheaper than veterinary treatment. Dry bedding, clean water, quarantine of new animals, and footbaths prevent the majority of infectious herd losses.",
            practicalExample = "Installing a simple covered disinfectant footbath and dedicated gumboots at a poultry house entrance keeps Newcastle and Gumboro viruses out.",
            steps = listOf(
                "Check feed intake and water levels first thing each morning.",
                "Quarantine newly purchased animals for 21 days away from the main herd.",
                "Keep housing ventilated at roof level without cold floor draughts.",
                "Call a licensed veterinarian immediately if fever, sudden drop in milk/eggs, or sudden deaths occur."
            ),
            commonMistakes = listOf("Mixing market-bought birds directly into existing flocks", "Allowing visitors inside brooding pens"),
            keyTakeaways = listOf("Quarantine new stock for 21 days", "Water drop is an early illness signal"),
            quiz = listOf(
                QuizQuestion(
                    "How long should newly purchased livestock be quarantined before joining your herd?",
                    listOf("24 hours", "3 days", "14–21 days"),
                    2,
                    "A 14–21 day isolation period allows hidden infections to surface safely."
                )
            )
        ),
        AcademyLesson(
            id = "modern_tech",
            trackName = "Modern Farming Technologies",
            title = "Digital Sensors, Hermetic Storage & Climate-Smart Tools",
            durationMinutes = 8,
            objectives = listOf(
                "Adopt high-ROI smallholder technologies like hermetic bags and soil testing",
                "Use verified weather forecasts to time field activities"
            ),
            explanation = "Modern agriculture doesn't require expensive machinery first—low-cost innovations like PICS hermetic grain bags, mobile soil testing, and drip kits cut losses dramatically.",
            practicalExample = "Storing 10 bags of dry maize in hermetic bags preserves grain cleanly for 6 months until post-harvest prices recover, without chemical dusting.",
            steps = listOf(
                "Check 7-day rainfall forecasts before land prep or top-dressing.",
                "Test grain dryness before sealing hermetic bags.",
                "Keep digital records of input spend per plot in AgriSmart Planner."
            ),
            commonMistakes = listOf("Sealing damp maize inside hermetic bags", "Relying on unverified social-media weather rumours"),
            keyTakeaways = listOf("Technology should solve a measurable loss", "Dry grain + hermetic storage protects value"),
            quiz = listOf(
                QuizQuestion(
                    "What must be true before sealing grain inside a hermetic storage bag?",
                    listOf("The grain must be thoroughly dried (≤13% moisture)", "The grain should be slightly damp", "Bags must be placed directly on bare wet soil"),
                    0,
                    "Moisture above 13% causes mould and spoilage even in airtight bags."
                )
            )
        ),
        AcademyLesson(
            id = "greenhouse_farming",
            trackName = "Greenhouse Farming",
            title = "Protected Cultivation: Ventilation, Trellising & Hygiene",
            durationMinutes = 10,
            objectives = listOf(
                "Manage greenhouse heat and humidity to protect pollination and prevent blight",
                "Maintain insect-netting integrity and footbath hygiene"
            ),
            explanation = "Greenhouses extend growing seasons and lift yields, but poorly ventilated tunnels quickly overheat (>35°C), sterilizing tomato pollen and encouraging mites and powdery mildew.",
            practicalExample = "Rolling up side-curtain vents by 8:00 AM and closing them around 5:00 PM stabilizes daytime humidity and reduces fungal spore germination.",
            steps = listOf(
                "Open roll-up side vents each morning before temperatures spike.",
                "Patch small tears in insect netting immediately to block whiteflies.",
                "Train indeterminate tomatoes up vertical twine and prune suckers weekly.",
                "Rotate crops or solarize beds between cycles."
            ),
            commonMistakes = listOf("Leaving curtains shut all day", "Using overhead sprinklers inside a greenhouse"),
            keyTakeaways = listOf("Airflow is critical in greenhouses", "Netting + footbaths keep pests outside"),
            quiz = listOf(
                QuizQuestion(
                    "Why is morning ventilation essential in a tomato greenhouse?",
                    listOf("It reduces excess humidity and prevents blossom-sterilizing heat spikes", "It dries out the soil instantly", "It attracts birds inside"),
                    0,
                    "Ventilation releases trapped night humidity and keeps temperatures safe for pollen viability."
                )
            )
        ),
        AcademyLesson(
            id = "irrigation_systems",
            trackName = "Irrigation Systems",
            title = "Drip Irrigation Layout, Pressure & Water Conservation",
            durationMinutes = 9,
            objectives = listOf(
                "Calculate basic gravity-tank head pressure and filtration needs",
                "Prevent emitter clogging and root-zone over-watering"
            ),
            explanation = "Drip irrigation delivers water directly to roots, using 40–60% less water than furrow or overhead watering while keeping leaves dry against fungal disease.",
            practicalExample = "Raising a 2,000 L tank on a 1.5 m sturdy stand provides gentle gravity pressure for a 1/8-acre vegetable drip kit without needing a fuel pump during delivery.",
            steps = listOf(
                "Install a screen or disc filter between the tank and mainline.",
                "Flush drip line end-caps every 2 weeks to clear silt.",
                "Water early morning (6–9 AM) and cover beds with dry mulch.",
                "Check soil moisture 10 cm deep with your hand before turning valves on."
            ),
            commonMistakes = listOf("Running muddy river water without a filter", "Watering on a rigid timer even after heavy rain"),
            keyTakeaways = listOf("Always filter drip water", "Flush end-lines regularly"),
            quiz = listOf(
                QuizQuestion(
                    "Which component prevents silt from blocking small drip emitters?",
                    listOf("A screen or disc filter", "A larger tank lid", "Wider plant spacing"),
                    0,
                    "Filtration traps sand and algae before water enters the drip tape."
                )
            )
        ),
        AcademyLesson(
            id = "organic_sustainable",
            trackName = "Organic & Sustainable Agriculture",
            title = "Composting, Mulching & Integrated Pest Management (IPM)",
            durationMinutes = 9,
            objectives = listOf(
                "Build hot aerobic compost in 8–12 weeks",
                "Apply IPM pyramid principles before considering any spray"
            ),
            explanation = "Sustainable farming builds living soil that holds water during dry spells and supports beneficial insects like ladybirds and hoverflies that eat aphids naturally.",
            practicalExample = "Alternating 'greens' (fresh kitchen/weed trimmings, manure) and 'browns' (dry maize stalks, sawdust, dry leaves) in a 1.5 m heap turns farm waste into rich humus.",
            steps = listOf(
                "Layer brown carbon material and green nitrogen material moistened like a wrung sponge.",
                "Turn the heap every 2–3 weeks to supply oxygen and kill weed seeds via heat.",
                "Plant flowering border strips (marigolds, coriander) to shelter pollinators and predators."
            ),
            commonMistakes = listOf("Using fresh un-composted hot manure directly on seedlings", "Spraying broad-spectrum chemicals that wipe out bees"),
            keyTakeaways = listOf("Compost needs air, moisture, and carbon-nitrogen balance", "Protect beneficial insects"),
            quiz = listOf(
                QuizQuestion(
                    "Why is compost turned every 2–3 weeks?",
                    listOf("To supply oxygen for aerobic decomposition and even heating", "To cool it permanently", "To dry it into dust"),
                    0,
                    "Aerobic microbes need oxygen to break down matter quickly without foul odours."
                )
            )
        ),
        AcademyLesson(
            id = "soil_health",
            trackName = "Soil Health",
            title = "Understanding Soil pH, Organic Matter & Soil Sampling",
            durationMinutes = 8,
            objectives = listOf(
                "Collect an accurate representative soil sample",
                "Understand why pH locks or unlocks fertilizer nutrients"
            ),
            explanation = "Even expensive fertilizer cannot work efficiently if soil pH is too acidic (<5.3) or too alkaline (>8.0), because phosphorus and micronutrients become chemically locked.",
            practicalExample = "A farmer whose maize stayed purple-stunted despite fertilizer discovered pH 4.8; applying agricultural lime per lab test restored nutrient uptake.",
            steps = listOf(
                "Walk a zig-zag path across uniform soil zones, collecting 10–15 cores (0–20 cm).",
                "Mix cores in a clean plastic bucket (avoid rusty metal buckets).",
                "Submit 500 g labelled with crop history to an accredited soil lab.",
                "Follow lab guidance on lime, manure, and basal nutrition."
            ),
            commonMistakes = listOf("Sampling right after applying fertilizer", "Mixing sandy valley soil with red hilltop soil in one bag"),
            keyTakeaways = listOf("Test different soil zones separately", "Fix pH and organic matter first"),
            quiz = listOf(
                QuizQuestion(
                    "What depth is standard for sampling topsoil for annual crops?",
                    listOf("Top 1 cm surface dust", "0–20 cm (root zone)", "1 meter deep"),
                    1,
                    "Most annual crop feeder roots occupy the top 0–20 cm layer."
                )
            )
        ),
        AcademyLesson(
            id = "pest_management",
            trackName = "Pest Management Education",
            title = "Scouting Thresholds & Safe Agrochemical Responsibility",
            durationMinutes = 9,
            objectives = listOf(
                "Distinguish pest damage from nutrient deficiency before acting",
                "Follow strict label safety, PPE, and Pre-Harvest Intervals (PHI)"
            ),
            explanation = "Calendar spraying wastes money and triggers pest resistance. Weekly scouting lets you act only when damage approaches economic thresholds—always respecting approved product labels.",
            practicalExample = "Checking 20 random tomato plants per block weekly reveals early whitefly hotspots on leaf undersides before virus spreads.",
            steps = listOf(
                "Scout weekly in a 'W' pattern across the field, checking leaf undersides.",
                "Remove heavily infested leaves or hand-pick early egg masses.",
                "If an approved product is required, read the exact label, wear PPE, respect water buffers, and honour the Pre-Harvest Interval (PHI).",
                "Consult an extension officer whenever symptoms are unclear."
            ),
            commonMistakes = listOf("Harvesting vegetables before the label's PHI expires", "Mixing unknown products together"),
            keyTakeaways = listOf("Never guess dosages", "Always obey Pre-Harvest Intervals and label PPE"),
            quiz = listOf(
                QuizQuestion(
                    "What does Pre-Harvest Interval (PHI) mean?",
                    listOf("The minimum days to wait after an approved application before harvesting", "Time spent planting seeds", "Storage time in bags"),
                    0,
                    "Honouring the PHI ensures produce is safe and free of illegal residues."
                )
            )
        ),
        AcademyLesson(
            id = "agribusiness",
            trackName = "Agribusiness",
            title = "Market-Led Farming & Finding Reliable Buyers",
            durationMinutes = 8,
            objectives = listOf(
                "Plan planting calendars around seasonal price peaks rather than glut months",
                "Evaluate cooperatives, contract farming, and direct wholesale channels"
            ),
            explanation = "Great yields still lose money if everyone harvests the same crop in the same glut week. Market-led farming reverses the sequence: research buyer specs and timing BEFORE planting.",
            practicalExample = "Timing irrigated onions or tomatoes to mature 4–6 weeks outside peak rain-fed harvest often secures 30–60% stronger wholesale prices.",
            steps = listOf(
                "Check historical price trends in Market Information before choosing varieties.",
                "Visit 2–3 local buyers or cooperatives to learn grading, packaging, and delivery terms.",
                "Form or join a farmer group to aggregate volume and lower transport cost per kg."
            ),
            commonMistakes = listOf("Planting solely because neighbours planted the same crop", "Relying on a single middleman on harvest day"),
            keyTakeaways = listOf("Sell before you sow", "Group aggregation improves bargaining power"),
            quiz = listOf(
                QuizQuestion(
                    "How do farmer cooperatives improve profitability for smallholders?",
                    listOf("By aggregating produce, lowering transport costs, and negotiating bulk buyer contracts", "By eliminating the need to water crops", "By guaranteeing weather"),
                    0,
                    "Aggregation gives smallholders scale, better input pricing, and direct buyer access."
                )
            )
        ),
        AcademyLesson(
            id = "farm_financial_management",
            trackName = "Farm Financial Management",
            title = "Gross Margin, Break-Even Yield & Separating Home vs. Farm Cash",
            durationMinutes = 9,
            objectives = listOf(
                "Track direct variable costs vs. fixed investments accurately",
                "Calculate break-even price and yield before committing capital"
            ),
            explanation = "Many profitable farms run out of cash because household spending mixes with farm working capital. Tracking every shilling in and out reveals which enterprise truly pays.",
            practicalExample = "If 1 acre of beans costs KES 22,000 and yields 7 bags, your break-even cost is KES 3,143 per bag—any price above that contributes to profit.",
            steps = listOf(
                "Record every expense (seed, tillage, labour, transport) on the day spent.",
                "Include family labour value when comparing crops honestly.",
                "Keep a separate farm envelope or mobile wallet from household expenses.",
                "Use AgriSmart's Business Calculator to test pessimistic vs. realistic prices."
            ),
            commonMistakes = listOf("Forgetting transport and bag costs in budgets", "Spending harvest revenue without setting aside next season's seed capital"),
            keyTakeaways = listOf("Revenue is not profit", "Reinvest working capital before celebrating"),
            quiz = listOf(
                QuizQuestion(
                    "If 1 acre costs KES 30,000 and yields 1,000 kg, what is the break-even price per kg?",
                    listOf("KES 15/kg", "KES 30/kg", "KES 60/kg"),
                    1,
                    "Break-even price = Total Cost (30,000) / Total Yield (1,000 kg) = KES 30/kg."
                )
            )
        ),
        AcademyLesson(
            id = "post_harvest_management",
            trackName = "Post-Harvest Management",
            title = "Reducing Spoilage: Cooling, Sorting, Drying & Grading",
            durationMinutes = 8,
            objectives = listOf(
                "Prevent field-heat spoilage in fresh vegetables and fruits",
                "Grade produce to capture higher prices from premium buyers"
            ),
            explanation = "Up to 25–35% of perishable farm produce is lost between harvest and market due to sun exposure, rough sacks, and mixing damaged items with healthy ones.",
            practicalExample = "Using rigid ventilated plastic crates instead of tightly stuffed 100-kg sacks cuts tomato crushing losses dramatically during road transport.",
            steps = listOf(
                "Harvest perishables early morning while produce is cool and turgid.",
                "Move crates immediately under a shaded collection shed.",
                "Sort out bruised or diseased items so rot does not spread.",
                "Dry grains on raised tarps—never bare soil—to prevent contamination."
            ),
            commonMistakes = listOf("Leaving picked tomatoes under midday sun", "Over-packing soft vegetables in tall polythene sacks"),
            keyTakeaways = listOf("Shade and rigid crates save perishables", "Grading separates premium prices from seconds"),
            quiz = listOf(
                QuizQuestion(
                    "What is the best time of day to harvest leafy greens and tomatoes?",
                    listOf("Midday under bright sun", "Early morning while cool", "During heavy rain"),
                    1,
                    "Morning harvest minimizes field heat and keeps produce crisp longer."
                )
            )
        )
    )
}
