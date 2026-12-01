package com.sovereignedge.pocketguide.data

typealias Outline = List<Pair<Float, Float>>

/**
 * A region of the game world on the app's drawn map. Coordinates are fractions of the drawing's width and height.
 * [area] is the region's share of the main island: a rough polygon that overshoots into the sea and is clipped to
 * [Regions.coast] when drawn. [shapes] are separate pieces of land (islands) that belong to the region.
 */
data class Region(
    val name: String,
    val tagline: String,
    val area: Outline,
    val shapes: List<Outline>,
    val label: Pair<Float, Float>,
    /** Where the map centres when this region is opened, and how far it zooms in. */
    val focus: Pair<Float, Float> = label,
    val zoom: Float = 2f,
)

/**
 * The six regions of Leonida as Rockstar has named them, laid out the way the game world is: one tall island with
 * Mount Kalaga across the north, Port Gellhorn on the west coast, Ambrosia around the lake, Vice City on the east
 * with its bay and barrier beach, Grassrivers across the south and west, and the Keys trailing off the southern tip.
 *
 * Everything here was drawn by hand for this app from the general layout of the world: a few dozen points per
 * outline, smoothed when painted, in the app's own colours. It is a simplified drawing, not the game's map artwork.
 * Players who want the real picture import their own; [Region.label] is then where the region's label starts out.
 */
object Regions {
    /** Width over height of the drawing. */
    const val ASPECT = 0.616f

    /** The main island's coastline. */
    val coast: Outline = listOf(0.1887f to 0.1686f, 0.2264f to 0.1453f, 0.2830f to 0.1105f, 0.3491f to 0.0814f, 0.4057f to 0.0640f, 0.4717f to 0.0523f, 0.5377f to 0.0581f, 0.5660f to 0.0698f, 0.6226f to 0.0872f, 0.6698f to 0.0930f, 0.7075f to 0.1163f, 0.7264f to 0.1570f, 0.7453f to 0.1919f, 0.7642f to 0.2326f, 0.7736f to 0.2733f, 0.7925f to 0.3140f, 0.8208f to 0.3488f, 0.8585f to 0.3779f, 0.8396f to 0.4070f, 0.7925f to 0.4302f, 0.7547f to 0.4651f, 0.7453f to 0.5116f, 0.7396f to 0.5581f, 0.7453f to 0.6047f, 0.7264f to 0.6453f, 0.7547f to 0.6744f, 0.7358f to 0.7093f, 0.7264f to 0.7442f, 0.7075f to 0.7791f, 0.6604f to 0.8023f, 0.6226f to 0.8140f, 0.5755f to 0.8430f, 0.5283f to 0.8605f, 0.4528f to 0.8663f, 0.4057f to 0.8547f, 0.3868f to 0.8314f, 0.3396f to 0.8140f, 0.3019f to 0.7965f, 0.2642f to 0.7616f, 0.2736f to 0.7384f, 0.2264f to 0.7151f, 0.1792f to 0.6802f, 0.1509f to 0.6453f, 0.1321f to 0.6105f, 0.0943f to 0.5872f, 0.0755f to 0.5465f, 0.0660f to 0.5116f, 0.0566f to 0.4651f, 0.0660f to 0.4186f, 0.0415f to 0.3779f, 0.0472f to 0.3430f, 0.0151f to 0.3140f, 0.0094f to 0.2791f, 0.0283f to 0.2500f, 0.0849f to 0.2384f, 0.1415f to 0.2442f, 0.1792f to 0.2500f, 0.1887f to 0.2209f, 0.1849f to 0.1919f)

    val all = listOf(
        Region("Mount Kalaga", "National park, forest and hills in the north", listOf(-0.1132f to -0.0698f, 1.1132f to -0.0698f, 1.1132f to 0.1744f, 0.7547f to 0.1744f, 0.6509f to 0.1977f, 0.5283f to 0.2384f, 0.4717f to 0.2733f, 0.4057f to 0.3140f, 0.2264f to 0.3140f, 0.2075f to 0.2302f, -0.1132f to 0.2302f), emptyList(), 0.3868f to 0.1860f, focus = 0.4623f to 0.1919f, zoom = 2.0f),
        Region("Port Gellhorn", "The worn-down west coast", listOf(-0.1132f to 0.2302f, 0.2075f to 0.2302f, 0.2264f to 0.3140f, 0.2358f to 0.3953f, 0.1887f to 0.4884f, -0.1132f to 0.4884f), emptyList(), 0.1358f to 0.3372f, focus = 0.1792f to 0.3837f, zoom = 2.3f),
        Region("Ambrosia", "Industry and sugar around the lake", listOf(0.4057f to 0.3140f, 0.4717f to 0.2733f, 0.5283f to 0.2384f, 0.6509f to 0.1977f, 0.7547f to 0.1744f, 1.1132f to 0.1744f, 1.1132f to 0.3837f, 0.8302f to 0.3895f, 0.7547f to 0.4477f, 0.6226f to 0.4477f, 0.4906f to 0.4012f, 0.3868f to 0.3953f), emptyList(), 0.4943f to 0.3698f, focus = 0.5943f to 0.3488f, zoom = 2.2f),
        Region("Grassrivers", "Swamp and wetland across the south", listOf(0.2264f to 0.3140f, 0.4057f to 0.3140f, 0.3868f to 0.3953f, 0.4906f to 0.4012f, 0.6226f to 0.4477f, 0.5660f to 0.5000f, 0.4189f to 0.5465f, 0.4189f to 0.6570f, 0.4811f to 0.6977f, 0.4943f to 0.7442f, 0.4943f to 0.8198f, 0.5660f to 0.8465f, 0.6226f to 0.8628f, 0.6226f to 1.0698f, -0.1132f to 1.0698f, -0.1132f to 0.4884f, 0.1887f to 0.4884f, 0.2358f to 0.3953f), emptyList(), 0.3623f to 0.6919f, focus = 0.3868f to 0.6512f, zoom = 1.7f),
        Region("Vice City", "The city, its bay and the beach", listOf(1.1132f to 0.3837f, 0.8302f to 0.3895f, 0.7547f to 0.4477f, 0.6226f to 0.4477f, 0.5660f to 0.5000f, 0.4189f to 0.5465f, 0.4189f to 0.6570f, 0.4811f to 0.6977f, 0.4943f to 0.7442f, 0.4943f to 0.8198f, 0.5660f to 0.8465f, 0.6226f to 0.8628f, 1.1132f to 0.8628f), listOf(
            listOf(0.8679f to 0.3837f, 0.9151f to 0.3895f, 0.9528f to 0.4244f, 0.9717f to 0.4767f, 0.9811f to 0.5349f, 0.9717f to 0.5814f, 0.9340f to 0.5872f, 0.9245f to 0.5349f, 0.9057f to 0.4767f, 0.8774f to 0.4302f),
            // Bay islands: Port Vice City, Gloriana Key, Dalton Island, Catalan Key and a northern islet.
            listOf(0.8849f to 0.6058f, 0.8748f to 0.6147f, 0.8484f to 0.6202f, 0.8158f to 0.6202f, 0.7893f to 0.6147f, 0.7792f to 0.6058f, 0.7893f to 0.5969f, 0.8158f to 0.5914f, 0.8484f to 0.5914f, 0.8748f to 0.5969f),
            listOf(0.8547f to 0.6616f, 0.8471f to 0.6712f, 0.8273f to 0.6771f, 0.8029f to 0.6771f, 0.7830f to 0.6712f, 0.7755f to 0.6616f, 0.7830f to 0.6521f, 0.8029f to 0.6461f, 0.8273f to 0.6461f, 0.8471f to 0.6521f),
            listOf(0.9660f to 0.6430f, 0.9599f to 0.6533f, 0.9439f to 0.6596f, 0.9241f to 0.6596f, 0.9080f to 0.6533f, 0.9019f to 0.6430f, 0.9080f to 0.6328f, 0.9241f to 0.6264f, 0.9439f to 0.6264f, 0.9599f to 0.6328f),
            listOf(0.7811f to 0.6860f, 0.7754f to 0.6949f, 0.7603f to 0.7004f, 0.7416f to 0.7004f, 0.7265f to 0.6949f, 0.7208f to 0.6860f, 0.7265f to 0.6772f, 0.7416f to 0.6717f, 0.7603f to 0.6717f, 0.7754f to 0.6772f),
            listOf(0.8340f to 0.5465f, 0.8289f to 0.5527f, 0.8157f to 0.5565f, 0.7994f to 0.5565f, 0.7862f to 0.5527f, 0.7811f to 0.5465f, 0.7862f to 0.5404f, 0.7994f to 0.5366f, 0.8157f to 0.5366f, 0.8289f to 0.5404f),
        ), 0.6642f to 0.5116f, focus = 0.7453f to 0.6047f, zoom = 1.9f),
        Region("Leonida Keys", "The island chain off the southern tip", emptyList(), listOf(
            listOf(0.5943f to 0.8605f, 0.6075f to 0.8698f, 0.5472f to 0.9186f, 0.4943f to 0.9442f, 0.4623f to 0.9477f, 0.4717f to 0.9302f, 0.5377f to 0.8953f),
            listOf(0.2642f to 0.9744f, 0.3302f to 0.9628f, 0.4057f to 0.9674f, 0.4245f to 0.9791f, 0.3585f to 0.9884f, 0.2830f to 0.9884f),
            listOf(0.0377f to 0.9302f, 0.0755f to 0.9070f, 0.1321f to 0.8977f, 0.1792f to 0.9186f, 0.1849f to 0.9535f, 0.1415f to 0.9767f, 0.0755f to 0.9791f, 0.0415f to 0.9593f),
            listOf(0.0283f to 0.9302f, 0.0244f to 0.9442f, 0.0151f to 0.9500f, 0.0058f to 0.9442f, 0.0019f to 0.9302f, 0.0058f to 0.9163f, 0.0151f to 0.9105f, 0.0244f to 0.9163f),
        ), 0.3500f to 0.9150f, focus = 0.4245f to 0.9360f, zoom = 1.6f),
    )

    // ---------- Scenery: belongs to no region, drawn for recognisability ----------

    /** Small offshore islands and sandbars. */
    val islets: List<Outline> = listOf(
        listOf(0.1887f to 0.1047f, 0.2358f to 0.0814f, 0.2830f to 0.0756f, 0.3019f to 0.0930f, 0.2547f to 0.1105f, 0.2075f to 0.1221f),
        listOf(0.2642f to 0.0523f, 0.3113f to 0.0291f, 0.3679f to 0.0093f, 0.3774f to 0.0174f, 0.3208f to 0.0407f, 0.2792f to 0.0605f),
        listOf(0.5660f to 0.0349f, 0.5581f to 0.0438f, 0.5374f to 0.0493f, 0.5117f to 0.0493f, 0.4909f to 0.0438f, 0.4830f to 0.0349f, 0.4909f to 0.0260f, 0.5117f to 0.0205f, 0.5374f to 0.0205f, 0.5581f to 0.0260f),
        listOf(0.6642f to 0.0674f, 0.6569f to 0.0763f, 0.6381f to 0.0818f, 0.6148f to 0.0818f, 0.5959f to 0.0763f, 0.5887f to 0.0674f, 0.5959f to 0.0586f, 0.6148f to 0.0531f, 0.6381f to 0.0531f, 0.6569f to 0.0586f),
        listOf(0.0849f to 0.2151f, 0.1132f to 0.1919f, 0.1509f to 0.1628f, 0.1736f to 0.1744f, 0.1415f to 0.2093f, 0.1038f to 0.2267f),
        listOf(0.8151f to 0.1802f, 0.8340f to 0.1860f, 0.8113f to 0.2442f, 0.7887f to 0.2465f),
        listOf(0.8075f to 0.2616f, 0.8264f to 0.2651f, 0.8453f to 0.3430f, 0.8302f to 0.3465f),
        listOf(0.1038f to 0.6163f, 0.1283f to 0.6337f, 0.1887f to 0.7267f, 0.1660f to 0.7349f, 0.1132f to 0.6628f),
        listOf(0.3057f to 0.8349f, 0.2990f to 0.8398f, 0.2830f to 0.8419f, 0.2670f to 0.8398f, 0.2604f to 0.8349f, 0.2670f to 0.8300f, 0.2830f to 0.8279f, 0.2990f to 0.8300f),
        listOf(0.2453f to 0.8023f, 0.2398f to 0.8073f, 0.2264f to 0.8093f, 0.2131f to 0.8073f, 0.2075f to 0.8023f, 0.2131f to 0.7974f, 0.2264f to 0.7953f, 0.2398f to 0.7974f),
    )

    /** Lakes and the open water of the wetlands. */
    val water: List<Outline> = listOf(
        listOf(0.5189f to 0.2733f, 0.5472f to 0.2535f, 0.5943f to 0.2465f, 0.6321f to 0.2616f, 0.6377f to 0.2965f, 0.6132f to 0.3256f, 0.5660f to 0.3349f, 0.5283f to 0.3198f, 0.5094f to 0.2965f),
        listOf(0.6321f to 0.1488f, 0.6274f to 0.1564f, 0.6151f to 0.1610f, 0.6000f to 0.1610f, 0.5877f to 0.1564f, 0.5830f to 0.1488f, 0.5877f to 0.1413f, 0.6000f to 0.1367f, 0.6151f to 0.1367f, 0.6274f to 0.1413f),
        listOf(0.3245f to 0.4477f, 0.3166f to 0.4545f, 0.2958f to 0.4587f, 0.2702f to 0.4587f, 0.2494f to 0.4545f, 0.2415f to 0.4477f, 0.2494f to 0.4408f, 0.2702f to 0.4366f, 0.2958f to 0.4366f, 0.3166f to 0.4408f),
        listOf(0.4302f to 0.4651f, 0.4201f to 0.4733f, 0.3937f to 0.4784f, 0.3610f to 0.4784f, 0.3346f to 0.4733f, 0.3245f to 0.4651f, 0.3346f to 0.4569f, 0.3610f to 0.4518f, 0.3937f to 0.4518f, 0.4201f to 0.4569f),
        listOf(0.4811f to 0.5116f, 0.4739f to 0.5185f, 0.4551f to 0.5227f, 0.4317f to 0.5227f, 0.4129f to 0.5185f, 0.4057f to 0.5116f, 0.4129f to 0.5048f, 0.4317f to 0.5006f, 0.4551f to 0.5006f, 0.4739f to 0.5048f),
        listOf(0.3736f to 0.5000f, 0.3671f to 0.5062f, 0.3501f to 0.5100f, 0.3291f to 0.5100f, 0.3121f to 0.5062f, 0.3057f to 0.5000f, 0.3121f to 0.4938f, 0.3291f to 0.4900f, 0.3501f to 0.4900f, 0.3671f to 0.4938f),
        listOf(0.1792f to 0.5640f, 0.2830f to 0.5558f, 0.3774f to 0.5674f, 0.3868f to 0.5791f, 0.2830f to 0.5721f, 0.1887f to 0.5814f),
        listOf(0.4121f to 0.6602f, 0.4016f to 0.6642f, 0.3818f to 0.6631f, 0.3603f to 0.6575f, 0.3454f to 0.6495f, 0.3426f to 0.6421f, 0.3531f to 0.6382f, 0.3729f to 0.6392f, 0.3944f to 0.6448f, 0.4094f to 0.6528f),
        listOf(0.3509f to 0.7442f, 0.3452f to 0.7497f, 0.3301f to 0.7530f, 0.3114f to 0.7530f, 0.2963f to 0.7497f, 0.2906f to 0.7442f, 0.2963f to 0.7387f, 0.3114f to 0.7353f, 0.3301f to 0.7353f, 0.3452f to 0.7387f),
    )

    /** High ground, shaded darker, and the ridge lines drawn across it. */
    val highlands: List<Outline> = listOf(
        listOf(0.1981f to 0.1744f, 0.2830f to 0.1163f, 0.4057f to 0.0721f, 0.4717f to 0.0814f, 0.5189f to 0.1279f, 0.5660f to 0.1744f, 0.5472f to 0.2326f, 0.4528f to 0.2616f, 0.4057f to 0.3081f, 0.2830f to 0.3140f, 0.2264f to 0.2791f, 0.1887f to 0.2326f),
        listOf(0.2075f to 0.3372f, 0.3019f to 0.3256f, 0.3774f to 0.3488f, 0.3585f to 0.3953f, 0.2642f to 0.4070f, 0.1981f to 0.3837f),
    )
    val ridges: List<Outline> = listOf(
        listOf(0.2642f to 0.1744f, 0.3396f to 0.1395f, 0.4245f to 0.1221f, 0.4811f to 0.1395f),
        listOf(0.2453f to 0.2267f, 0.3208f to 0.1977f, 0.4057f to 0.1919f, 0.4811f to 0.2093f),
        listOf(0.2830f to 0.2733f, 0.3585f to 0.2500f, 0.4340f to 0.2384f),
        listOf(0.2358f to 0.3605f, 0.2925f to 0.3488f, 0.3491f to 0.3663f),
    )

    /** Built-up areas. */
    val urban: List<Outline> = listOf(
        listOf(0.6226f to 0.4651f, 0.7453f to 0.4651f, 0.7453f to 0.6047f, 0.7264f to 0.6453f, 0.7358f to 0.7093f, 0.7075f to 0.7791f, 0.6226f to 0.8140f, 0.5755f to 0.8023f, 0.5660f to 0.7209f, 0.5472f to 0.6512f, 0.5660f to 0.5581f),
        listOf(0.0151f to 0.2791f, 0.0283f to 0.2500f, 0.0849f to 0.2384f, 0.1321f to 0.2465f, 0.1226f to 0.2849f, 0.0566f to 0.2965f),
        listOf(0.4057f to 0.2907f, 0.4811f to 0.2767f, 0.5189f to 0.3047f, 0.5000f to 0.3488f, 0.4245f to 0.3488f),
        listOf(0.5623f to 0.7442f, 0.5522f to 0.7592f, 0.5258f to 0.7685f, 0.4931f to 0.7685f, 0.4667f to 0.7592f, 0.4566f to 0.7442f, 0.4667f to 0.7291f, 0.4931f to 0.7199f, 0.5258f to 0.7199f, 0.5522f to 0.7291f),
        listOf(0.1623f to 0.5465f, 0.1536f to 0.5615f, 0.1310f to 0.5708f, 0.1030f to 0.5708f, 0.0803f to 0.5615f, 0.0717f to 0.5465f, 0.0803f to 0.5315f, 0.1030f to 0.5222f, 0.1310f to 0.5222f, 0.1536f to 0.5315f),
        listOf(0.7170f to 0.3372f, 0.7736f to 0.3314f, 0.8208f to 0.3488f, 0.8302f to 0.3953f, 0.7547f to 0.4070f),
    )

    /** Airport aprons, and runways as line segments. */
    val airfields: List<Outline> = listOf(
        listOf(0.4245f to 0.5698f, 0.5566f to 0.5558f, 0.5887f to 0.6279f, 0.4623f to 0.6512f),
    )
    val runways: List<Outline> = listOf(
        listOf(0.4434f to 0.5837f, 0.5660f to 0.5709f),
        listOf(0.4528f to 0.6023f, 0.5755f to 0.5895f),
        listOf(0.4830f to 0.6256f, 0.5698f to 0.6372f),
        listOf(0.0755f to 0.9651f, 0.1415f to 0.9128f),
        listOf(0.0981f to 0.9721f, 0.1623f to 0.9221f),
    )

    /** Main roads on the island, and the bridges and causeways that cross water. */
    val roads: List<Outline> = listOf(
        listOf(0.6792f to 0.1105f, 0.7264f to 0.1860f, 0.7547f to 0.2674f, 0.7736f to 0.3488f, 0.7358f to 0.4186f, 0.6792f to 0.4651f, 0.6604f to 0.5465f, 0.6509f to 0.6279f, 0.6321f to 0.7093f, 0.6038f to 0.7907f, 0.5660f to 0.8023f),
        listOf(0.1792f to 0.2500f, 0.2642f to 0.2616f, 0.3774f to 0.2500f, 0.4906f to 0.2384f, 0.5660f to 0.2267f, 0.6604f to 0.1977f, 0.7264f to 0.1860f),
        listOf(0.1792f to 0.2500f, 0.1604f to 0.3372f, 0.1321f to 0.4070f, 0.1792f to 0.4884f, 0.2830f to 0.5291f, 0.3962f to 0.5407f, 0.5283f to 0.5465f, 0.6604f to 0.5465f),
        listOf(0.2075f to 0.3721f, 0.3396f to 0.3837f, 0.4717f to 0.3779f, 0.6038f to 0.3837f, 0.7358f to 0.3953f, 0.8302f to 0.3837f),
        listOf(0.1792f to 0.4884f, 0.1698f to 0.5581f, 0.2264f to 0.6279f, 0.3208f to 0.6977f, 0.4340f to 0.7442f, 0.5094f to 0.7442f, 0.6038f to 0.7907f),
        listOf(0.2830f to 0.1279f, 0.3774f to 0.1105f, 0.4717f to 0.1163f, 0.5094f to 0.1628f, 0.4528f to 0.2093f, 0.3396f to 0.2151f, 0.2830f to 0.1860f, 0.2830f to 0.1279f),
        listOf(0.5094f to 0.3372f, 0.5660f to 0.3488f, 0.6415f to 0.3372f, 0.6604f to 0.2907f, 0.6415f to 0.2442f, 0.5660f to 0.2267f),
    )
    val bridges: List<Outline> = listOf(
        listOf(0.7453f to 0.5581f, 0.8208f to 0.5698f, 0.9245f to 0.5581f),
        listOf(0.7358f to 0.6512f, 0.8491f to 0.6337f, 0.9340f to 0.5814f),
        listOf(0.8302f to 0.3837f, 0.8774f to 0.4012f),
        listOf(0.5660f to 0.8023f, 0.5849f to 0.8547f, 0.5472f to 0.9128f, 0.4811f to 0.9442f, 0.4057f to 0.9709f, 0.3491f to 0.9744f, 0.2642f to 0.9744f, 0.1849f to 0.9535f),
    )

    /** County names as they appear on the game's map, with where to write them. */
    val counties: List<Pair<String, Pair<Float, Float>>> = listOf(
        "Lummox County" to (0.4585f to 0.1302f),
        "Kelly County" to (0.2830f to 0.4326f),
        "Leonard County" to (0.7019f to 0.3047f),
        "Vice-Dale County" to (0.8302f to 0.6105f),
        "Mariana County" to (0.2830f to 0.7767f),
    )

    val names: List<String> get() = all.map { it.name }

    /** Other spellings a model may use for a region, as lowercase letters only. */
    private val aliases = mapOf(
        "Mount Kalaga" to listOf("kalaga", "mtkalaga", "mountkalaganationalpark", "mtkalaganationalpark", "kalaganationalpark"),
        "Port Gellhorn" to listOf("gellhorn"),
        "Vice City" to listOf("vicebeach", "vicecitybeach"),
        "Leonida Keys" to listOf("keys", "thekeys", "leonidakeys"),
    )

    /** Words distinctive enough that finding one inside a longer answer ("Mt. Kalaga National Park") settles the region. */
    private val markers = mapOf(
        "Mount Kalaga" to "kalaga", "Port Gellhorn" to "gellhorn", "Ambrosia" to "ambrosia",
        "Grassrivers" to "grassrivers", "Vice City" to "vicecity", "Leonida Keys" to "leonidakeys",
    )

    /**
     * Maps whatever spelling a model used ("vice city", "The Keys", "Mt. Kalaga National Park") to a region name, or
     * "" when it names none. A whole-name or alias match is tried first; after that only a region's distinctive word
     * counts, so "Leonida" (the whole state) or a fragment like "city" is not mistaken for a region.
     */
    fun canonical(raw: String): String {
        val key = raw.lowercase().filter { it.isLetter() }.removePrefix("the")
        if (key.isEmpty()) return ""
        all.firstOrNull { region ->
            key == region.name.lowercase().filter { it.isLetter() } || aliases[region.name].orEmpty().any { it.removePrefix("the") == key }
        }?.let { return it.name }
        return all.firstOrNull { region -> key.contains(markers.getValue(region.name)) }?.name ?: ""
    }

    /** The region at a point of the drawing, or null for open sea. Islands are small, so the Keys get a generous zone. */
    fun at(x: Float, y: Float): Region? {
        all.firstOrNull { region -> region.shapes.any { inside(it, x, y) } }?.let { return it }
        if (inside(coast, x, y)) return all.firstOrNull { it.area.isNotEmpty() && inside(it.area, x, y) }
        return all.last().takeIf { y > 0.895f && x in 0f..1f }
    }

    private fun inside(polygon: Outline, x: Float, y: Float): Boolean {
        var hit = false
        var j = polygon.lastIndex
        for (i in polygon.indices) {
            val (xi, yi) = polygon[i]
            val (xj, yj) = polygon[j]
            if ((yi > y) != (yj > y) && x < (xj - xi) * (y - yi) / (yj - yi) + xi) hit = !hit
            j = i
        }
        return hit
    }
}
