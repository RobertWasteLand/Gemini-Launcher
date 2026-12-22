package GL_Java.GM_Skeletons;

import me.zed_0xff.zombie_buddy.Patch;

@Patch(className = "zombie.ai.states.WalkTowardNetworkState", methodName = "execute")
public final class GM_Skeletons_Walk_Patch {
    private GM_Skeletons_Walk_Patch() {
    }

    @Patch.OnEnter
    public static void GM_Enter(@Patch.Argument(0) Object body) {
        GM_Skeletons.GM_Step(body);
    }

    @Patch.OnExit(onThrowable = Throwable.class)
    public static void GM_Exit() {
        GM_Skeletons.GM_Stepped();
    }
}
