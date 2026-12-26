package app.acqua

/** No implicit upload, no image transmission through the current text-only protocol. */
object MdoAiRouting {
    enum class Route { LOCAL, CLOUD, NONE }
    fun choose(photo:Boolean,preferLocal:Boolean,localReady:Boolean,cloudReady:Boolean):Route=when{
        photo||preferLocal->if(localReady)Route.LOCAL else Route.NONE
        cloudReady->Route.CLOUD
        localReady->Route.LOCAL
        else->Route.NONE
    }
}
