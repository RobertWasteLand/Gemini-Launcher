package GL_Java.GM_Skeletons;

import me.zed_0xff.zombie_buddy.Patch;

@Patch(className = "zombie.characters.IsoZombie", methodName = "setBecomeCrawler")
public final class GM_Skeletons_Crawl_Patch {
    private GM_Skeletons_Crawl_Patch() {
    }

    @Patch.OnEnter(skipOn = true)
    public static boolean GM_Enter(@Patch.This Object zombie, @Patch.Argument(0) boolean crawler) {
        return crawler && GM_Skeletons.GM_Is(zombie);
    }
}
