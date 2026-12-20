package GL_Java.GL_Core;

import java.io.File;
import java.lang.reflect.Field;
import java.util.concurrent.ThreadLocalRandom;

import zombie.GameWindow;
import zombie.ZomboidFileSystem;
import zombie.core.Core;
import zombie.core.SpriteRenderer;
import zombie.core.Translator;
import zombie.core.fonts.AngelCodeFont;
import zombie.core.raknet.UdpConnection;
import zombie.core.textures.Texture;
import zombie.gameStates.GameLoadingState;
import zombie.input.JoypadManager;
import zombie.network.GameClient;
import zombie.ui.TextManager;
import zombie.ui.UIFont;

public final class GL_Loading {
    static final String GL_Pack_Mod = "GM_UserInterface";
    static final float GL_Title_Top = 90.0f;
    static final float GL_Title_Scale = 2.2517f;
    static final float GL_Runner_Feet = 960.0f;
    static final int GL_Runner_W = 256;
    static final int GL_Runner_H = 176;
    static final int GL_Runner_Middle = 92;
    static final int GL_Runner_Columns = 8;
    static final int GL_Runner_Run = 16;
    static final int GL_Runner_Trip = 24;
    static final float GL_Runner_Rate = 24.0f;
    static final float GL_Status_Top = 1000.0f;
    static final float GL_Warning_Top = 1060.0f;
    static final float GL_Tip_Middle = 1245.0f;
    static final float GL_Tip_Seconds = 8.0f;
    static final String[] GL_Tips = {"Don't Feed The Dragons!", "Magic Kills!", "Fairies Steal Shoes!", "To Arms! Fellow Knights!"};
    static final float GL_Warning_Share = 0.8f;
    static final int GL_Line_Height = 15;
    static final float GL_Night_R = 43.0f / 255.0f;
    static final float GL_Night_G = 33.0f / 255.0f;
    static final float GL_Night_B = 46.0f / 255.0f;
    static final float GL_Text_Shade = 0.85f;
    static final float GL_Fade_Seconds = 0.35f;
    static final float[] GL_Intro_Times = {0.0f, 7.0f, 15.0f, 33.0f};

    private static boolean GL_Loading_Off;
    private static Texture GL_Title;
    private static Texture GL_Frame;
    private static Texture GL_Runner;
    private static Texture GL_Letters;
    private static AngelCodeFont GL_Font;
    private static Field GL_New_Game;
    private static Field GL_Player_Created;
    private static Field GL_Done;
    private static Field GL_Time;
    private static Field GL_Stage;
    private static Field GL_Click_Alpha;
    private static Field GL_Port_Warning;
    private static float GL_Last = Float.MAX_VALUE;
    private static int GL_Trip_From;
    private static int GL_Tip_First;

    private GL_Loading() {
    }

    static void GL_Ask() {
        if (GL_Loading_Off) {
            return;
        }
        try {
            if (GL_Wanted() && GL_Font == null) {
                GL_Load();
            }
        } catch (Throwable t) {
            GL_Off(t);
        }
    }

    private static boolean GL_Wanted() {
        return ZomboidFileSystem.instance.getModIDs().contains(GL_Pack_Mod);
    }

    public static void GL_Draw() {
        if (GL_Loading_Off) {
            return;
        }
        Object state = GameWindow.states.current;
        if (!(state instanceof GameLoadingState) || GameLoadingState.worldVersionError || GameLoadingState.convertingWorld) {
            return;
        }
        try {
            if (!GL_Wanted()) {
                return;
            }
            if (GL_Font == null && !GL_Load()) {
                GL_Intro_Draw.GL_Fill();
                return;
            }
            GL_Screen(state);
        } catch (Throwable t) {
            GL_Off(t);
        }
    }

    static void GL_Fields() throws NoSuchFieldException {
        GL_New_Game = GL_Field("newGame");
        GL_Player_Created = GL_Field("playerCreated");
        GL_Done = GL_Field("done");
        GL_Time = GL_Field("time");
        GL_Stage = GL_Field("stage");
        GL_Click_Alpha = GL_Field("clickToSkipAlpha");
        GL_Port_Warning = GL_Field("text");
    }

    private static Field GL_Field(String name) throws NoSuchFieldException {
        Field field = GameLoadingState.class.getDeclaredField(name);
        field.setAccessible(true);
        return field;
    }

    private static boolean GL_Load() throws Exception {
        if (GL_Letters == null) {
            GL_Fields();
            GL_Title = GL_Menu.GL_Picture("GM_Title", GL_Intro_Art.GL_Art_Pixel);
            GL_Frame = GL_Menu.GL_Picture("GM_MainMenu_Frame", GL_Intro_Art.GL_Art_Pixel);
            GL_Runner = GL_Menu.GL_Picture("GL_Loading_Skeleton", GL_Intro_Art.GL_Art_Pixel);
            GL_Letters = GL_Menu.GL_Picture("GL_Alagard", GL_Intro_Art.GL_Art_Pixel);
        }
        if (GL_Title.isFailure() || GL_Frame.isFailure() || GL_Runner.isFailure() || GL_Letters.isFailure()) {
            throw new IllegalStateException("a loading picture did not load");
        }
        if (!GL_Title.isReady() || !GL_Frame.isReady() || !GL_Runner.isReady() || !GL_Letters.isReady()) {
            return false;
        }
        GL_Font = new AngelCodeFont(new File(GL_Intro_Art.GL_Art_Pictures + "GL_Alagard.fnt").getAbsolutePath(), GL_Letters);
        return true;
    }

    private static void GL_Screen(Object state) throws IllegalAccessException {
        Core core = Core.getInstance();
        int w = core.getScreenWidth();
        int h = core.getScreenHeight();
        float s = h / GL_Menu.GL_Menu_Height;
        int unit = Math.max(1, Math.round(2.0f * s));
        float time = GL_Time.getFloat(state);
        boolean ready = GL_Ready(time);
        SpriteRenderer.instance.renderi(null, 0, 0, w, h, GL_Night_R, GL_Night_G, GL_Night_B, 1.0f, null);
        GL_Intro_Draw.GL_Blend_Normal();
        GL_Menu.GL_Frame_Draw(GL_Frame, w, h);
        int tw = Math.round(GL_Title.getWidth() * GL_Title_Scale * s);
        int th = Math.round(GL_Title.getHeight() * GL_Title_Scale * s);
        GL_Menu.GL_Part(GL_Title, 0, 0, GL_Title.getWidth(), GL_Title.getHeight(), (w - tw) / 2, Math.round(GL_Title_Top * s), tw, th);
        if (time < GL_Last) {
            GL_Trip_From = Integer.MAX_VALUE;
            GL_Tip_First = ThreadLocalRandom.current().nextInt(GL_Tips.length);
        }
        GL_Last = time;
        int frame = GL_Runner_Frame((int) (time * GL_Runner_Rate), ready);
        int rh = GL_Runner_H * unit;
        GL_Menu.GL_Part(GL_Runner, frame % GL_Runner_Columns * GL_Runner_W, frame / GL_Runner_Columns * GL_Runner_H, GL_Runner_W, GL_Runner_H, w / 2 - GL_Runner_Middle * unit, Math.round(GL_Runner_Feet * s) - rh, GL_Runner_W * unit, rh);
        GL_Status(state, ready, w / 2, s, unit);
        GL_Advice(state, time, w / 2, Math.round(GL_Tip_Middle * s) - GL_Line_Height * unit / 2, unit);
        if (time < GL_Fade_Seconds) {
            SpriteRenderer.instance.renderi(null, 0, 0, w, h, 0.0f, 0.0f, 0.0f, 1.0f - time / GL_Fade_Seconds, null);
        }
    }

    private static boolean GL_Ready(float time) throws IllegalAccessException {
        return GL_Done.getBoolean(null) && GL_Player_Created.getBoolean(null) && (!GL_New_Game.getBoolean(null) || time >= GL_Intro_Times[3] || Core.getInstance().isTutorial());
    }

    private static int GL_Runner_Frame(int step, boolean ready) {
        if (ready && GL_Trip_From == Integer.MAX_VALUE) {
            GL_Trip_From = (step / GL_Runner_Run + 1) * GL_Runner_Run;
        }
        return step < GL_Trip_From ? step % GL_Runner_Run : GL_Runner_Run + Math.min(step - GL_Trip_From, GL_Runner_Trip - 1);
    }

    private static void GL_Status(Object state, boolean ready, int middle, float s, int unit) throws IllegalAccessException {
        int top = Math.round(GL_Status_Top * s);
        if (ready) {
            GL_Start(middle, top, unit, GL_Click_Alpha.getFloat(state));
        } else if (!GL_Done.getBoolean(null) || !GL_Player_Created.getBoolean(null)) {
            String status = GameLoadingState.gameLoadingString;
            GL_Write(status == null || status.isEmpty() ? Translator.getText("UI_Loading") : status, middle, top, unit, GL_Text_Shade, 1.0f);
        }
        UdpConnection connection = GameClient.connection;
        if (GameClient.client && connection != null && connection.getConnectionType() == UdpConnection.ConnectionType.Steam) {
            String warning = (String) GL_Port_Warning.get(state);
            int size = GL_Font.getWidth(warning) * unit > 2 * middle * GL_Warning_Share ? Math.max(1, unit - 1) : unit;
            GL_Write(warning, middle, Math.round(GL_Warning_Top * s), size, 1.0f, 0.4f, 0.35f, 1.0f);
        }
    }

    private static void GL_Start(int middle, int top, int unit, float alpha) {
        if (GameWindow.activatedJoyPad == null || JoypadManager.instance.joypadList.isEmpty()) {
            GL_Write(Translator.getText("UI_ClickToSkip"), middle, top, unit, 1.0f, alpha);
            return;
        }
        String text = Translator.getText("UI_PressAToStart");
        GL_Write(text, middle, top, unit, 1.0f, alpha);
        String style = Core.getInstance().getOptionControllerButtonStyle() == 1 ? "XBOX" : "PS4";
        Texture button = Texture.getSharedTexture("media/ui/controller/" + style + "_A.png", GL_Intro_Art.GL_Art_Smooth);
        if (button != null) {
            int wide = GL_Plain(text) ? GL_Font.getWidth(text) * unit : TextManager.instance.MeasureStringX(UIFont.NewMedium, text);
            int x = middle - wide / 2 - GL_Line_Height * unit - button.getWidth();
            int y = top + (GL_Line_Height * unit - button.getHeight()) / 2;
            SpriteRenderer.instance.renderi(button, x, y, button.getWidth(), button.getHeight(), 1.0f, 1.0f, 1.0f, alpha, null);
        }
    }

    private static void GL_Advice(Object state, float time, int middle, int top, int unit) throws IllegalAccessException {
        int stage = GL_Stage.getInt(state);
        if (stage >= 0 && stage < GL_Intro_Times.length - 1) {
            float alpha = Math.min(time - GL_Intro_Times[stage], (GL_Intro_Times[stage + 1] - time) / 2.0f);
            GL_Write(Translator.getText("UI_Intro" + (stage + 1)), middle, top, unit, 1.0f, Math.max(0.0f, Math.min(1.0f, alpha)));
            return;
        }
        GL_Write(GL_Tips[(GL_Tip_First + (int) (time / GL_Tip_Seconds)) % GL_Tips.length], middle, top, unit, GL_Text_Shade, 1.0f);
    }

    private static void GL_Write(String text, int middle, int top, int unit, float shade, float alpha) {
        GL_Write(text, middle, top, unit, shade, shade, shade, alpha);
    }

    private static void GL_Write(String text, int middle, int top, int unit, float r, float g, float b, float alpha) {
        if (GL_Plain(text)) {
            GL_Font.drawString(middle - GL_Font.getWidth(text) * unit / 2, top, unit, text, r, g, b, alpha, 0, text.length() - 1);
        } else {
            TextManager.instance.DrawStringCentre(UIFont.NewMedium, middle, top, text, r, g, b, alpha);
        }
    }

    private static boolean GL_Plain(String text) {
        for (int i = 0; i < text.length(); i++) {
            if (text.charAt(i) < ' ' || text.charAt(i) > '~') {
                return false;
            }
        }
        return true;
    }

    private static void GL_Off(Throwable t) {
        GL_Loading_Off = true;
        System.out.println("[GL_Java] GL_Core loading screen off: " + (t instanceof IllegalStateException ? t.getMessage() : t));
    }
}
