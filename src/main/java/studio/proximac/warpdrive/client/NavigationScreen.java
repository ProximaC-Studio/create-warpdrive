package studio.proximac.warpdrive.client;

import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.PacketDistributor;
import studio.proximac.warpdrive.navigation.NavReply;
import studio.proximac.warpdrive.navigation.NavRequest;
import studio.proximac.warpdrive.navigation.TerrainGrid;
import studio.proximac.warpdrive.warp.JumpService;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** A scaled, non-pausing navigation display. All terrain and jump decisions come from the server. */
public final class NavigationScreen extends Screen {
    private static final int W = 620, H = 390, MAP_X = 20, MAP_Y = 70, MAP_SIZE = 240;
    private static final int BG = 0xff10191f, PANEL = 0xff19282e, EDGE = 0xff344b50, BRASS = 0xffcba36a;
    private static final int TEXT = 0xffc6d9d8, DIM = 0xff78918f, LIGHT = 0xff8be4dd, WARN = 0xffffb86c;
    private record Segment(float ax, float ay, float bx, float by) {}
    private NavReply data;
    private Vec3 target;
    private List<Segment> contours = List.of();
    private String status = "";
    private float scale, left, top;
    private int ticks, lastRequest, pendingSince = -1;

    private NavigationScreen(NavReply data) {
        super(Component.translatable("screen.warpdrive.navigation"));
        this.data = data;
        this.target = data.center().add(32, 8, 0);
        rebuildContours();
    }

    public static void receive(NavReply reply) {
        Minecraft mc = Minecraft.getInstance();
        if (reply.open()) {
            mc.setScreen(new NavigationScreen(reply));
        } else if (mc.screen instanceof NavigationScreen screen && screen.data.console().equals(reply.console())) {
            if (reply.result() == NavReply.STARTED) {
                mc.setScreen(null);
                return;
            }
            screen.pendingSince = -1;
            screen.data = reply;
            screen.rebuildContours();
            if (reply.result() == NavReply.NO_ARMILLARY) screen.status = "No Armillary on this group";
            else if (reply.result() == NavReply.INVALID) screen.status = "Invalid destination";
            else if (reply.result() >= 0 && reply.result() < JumpService.Result.values().length) {
                String reason = JumpService.Result.values()[reply.result()].name().toLowerCase(Locale.ROOT);
                screen.status = Component.translatable("message.warpdrive.jump_" + reason).getString();
            }
        }
    }

    @Override public boolean isPauseScreen() { return false; }

    @Override public void tick() {
        ticks++;
        if (pendingSince >= 0 && ticks - pendingSince > 60) {
            pendingSince = -1;
            status = "No response. Move closer and reopen the console if needed.";
        }
        if (ticks % 60 == 0 && pendingSince < 0) request(false, data.mapX(), data.mapZ());
    }

    private void request(boolean engage, int x, int z) {
        if (ticks - lastRequest < 12 || pendingSince >= 0) { status = "Please wait for the console"; return; }
        if (!TerrainGrid.validCenter(x, z, data.center().x, data.center().z)) {
            status = "Scan center is outside the 256-block range"; return;
        }
        lastRequest = ticks;
        pendingSince = ticks;
        PacketDistributor.sendToServer(new NavRequest(data.console(), engage, x, z, target));
    }

    private void rebuildContours() {
        List<Segment> lines = new ArrayList<>();
        int n = TerrainGrid.SIZE;
        short[] h = data.heights();
        for (int z = 0; z < n - 1; z++) for (int x = 0; x < n - 1; x++) {
            int[] v = {h[z*n+x], h[z*n+x+1], h[(z+1)*n+x+1], h[(z+1)*n+x]};
            boolean unknown = false;
            for (int value : v) if (value == TerrainGrid.UNKNOWN) unknown = true;
            if (unknown) continue;
            int min = Math.min(Math.min(v[0], v[1]), Math.min(v[2], v[3]));
            int max = Math.max(Math.max(v[0], v[1]), Math.max(v[2], v[3]));
            for (int hgt = Math.floorDiv(min, 16) * 16 + 16; hgt <= max; hgt += 16) {
                float[] px = new float[4], py = new float[4];
                int count = 0;
                for (int edge = 0; edge < 4; edge++) {
                    int next = (edge + 1) & 3;
                    if ((v[edge] < hgt) == (v[next] < hgt)) continue;
                    float t = (float)(hgt - v[edge]) / (v[next] - v[edge]);
                    float[] cx = {0, 1, 1, 0}, cy = {0, 0, 1, 1};
                    px[count] = x + cx[edge] + t * (cx[next] - cx[edge]);
                    py[count] = z + cy[edge] + t * (cy[next] - cy[edge]);
                    count++;
                }
                for (int i = 0; i + 1 < count; i += 2)
                    lines.add(new Segment(px[i] * 10, py[i] * 10, px[i+1] * 10, py[i+1] * 10));
            }
        }
        contours = List.copyOf(lines);
    }

    @Override public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        g.fill(0, 0, width, height, 0xd0091014);
        scale = Math.min((width - 12f) / W, (height - 12f) / H);
        if (scale <= 0) return;
        left = (width - W * scale) / 2; top = (height - H * scale) / 2;
        g.pose().pushPose();
        g.pose().translate(left, top, 0); g.pose().scale(scale, scale, 1);
        g.fill(0, 0, W, H, EDGE); g.fill(2, 2, W-2, H-2, BG);
        g.fill(12, 12, 16, 42, BRASS);
        text(g, "WARPDRIVE  /  NAVIGATION", 24, 16, TEXT);
        text(g, "FLIGHT SYSTEMS     •     TERRAIN SURVEY", 24, 32, DIM);
        g.fill(20, 49, 600, 50, EDGE);
        text(g, "01  TOPOGRAPHIC RADAR", 20, 54, BRASS);
        text(g, "02  HULL TELEMETRY", 282, 54, BRASS);
        panel(g, MAP_X-2, MAP_Y-2, MAP_SIZE+4, MAP_SIZE+4);
        drawMap(g);
        panel(g, 282, 70, 318, 125);
        drawHull(g);
        text(g, "FIELD CHARGE", 282, 202, DIM);
        g.fill(282, 220, 600, 228, EDGE);
        int charge = Math.max(0, Math.min(318, (int)(318 * data.charge())));
        g.fill(282, 220, 282 + charge, 228, LIGHT);
        text(g, Math.round(data.charge() * 100) + "%", 550, 201, LIGHT);
        text(g, "DESTINATION", 282, 238, BRASS);
        text(g, String.format(Locale.ROOT, "X %.0f   Y %.0f   Z %.0f", target.x, target.y, target.z), 282, 255, TEXT);
        button(g, 282, 276, 52, 26, "Y -8"); button(g, 340, 276, 52, 26, "Y +8");
        double range = target.distanceTo(data.center());
        text(g, String.format(Locale.ROOT, "%.1f blocks", range), 410, 284, range >= 8 && range <= 256 ? DIM : WARN);
        button(g, 282, 314, 318, 30, "ENGAGE WARP");
        button(g, 20, 318, 55, 26, "WEST"); button(g, 81, 318, 55, 26, "EAST");
        button(g, 142, 318, 55, 26, "NORTH"); button(g, 203, 318, 57, 26, "SOUTH");
        g.fill(20, 354, 600, 355, EDGE);
        String footer = status.isEmpty() ? "Select terrain on the radar. ESC closes the console." : status;
        text(g, font.plainSubstrByWidth(footer, 575), 20, 364, status.isEmpty() ? DIM : WARN);
        g.pose().popPose();
    }

    private void drawMap(GuiGraphics g) {
        int n = TerrainGrid.SIZE;
        for (int z = 0; z < n-1; z++) for (int x = 0; x < n-1; x++) {
            int h = data.heights()[z*n+x], px = MAP_X+x*10, py = MAP_Y+z*10;
            int color;
            if (h == TerrainGrid.UNKNOWN) color = ((x+z)&1) == 0 ? 0xff18252a : 0xff1d2b30;
            else {
                int v = Math.max(0, Math.min(100, (h + 64) / 3));
                color = 0xff000000 | ((25+v/3)<<16) | ((55+v/2)<<8) | (58+v/3);
            }
            g.fill(px, py, px+10, py+10, color);
        }
        g.pose().pushPose(); g.pose().translate(MAP_X, MAP_Y, 0);
        for (Segment s : contours) line(g, s.ax, s.ay, s.bx, s.by, 0xff6ba29b);
        for (int i = 0; i <= 24; i += 4) {
            g.fill(i*10, 0, i*10+1, 240, 0x554c7774);
            g.fill(0, i*10, 240, i*10+1, 0x554c7774);
        }
        double angle = ticks * 0.035;
        float dx = (float)Math.cos(angle), dy = (float)Math.sin(angle);
        float len = 119 / Math.max(Math.abs(dx), Math.abs(dy));
        line(g, 120, 120, 120+dx*len, 120+dy*len, 0xff75c6bc);
        float sx = 120 + (float)((data.center().x - data.mapX()) * 1.25);
        float sz = 120 + (float)((data.center().z - data.mapZ()) * 1.25);
        if (sx >= 0 && sx < 240 && sz >= 0 && sz < 240) {
            g.fill((int)sx-3, (int)sz-3, (int)sx+4, (int)sz+4, BRASS);
        }
        float tx = 120 + (float)((target.x - data.mapX()) * 1.25);
        float tz = 120 + (float)((target.z - data.mapZ()) * 1.25);
        if (tx >= 5 && tx < 235 && tz >= 5 && tz < 235) {
            line(g, tx-5, tz, tx+5, tz, LIGHT); line(g, tx, tz-5, tx, tz+5, LIGHT);
        }
        g.pose().popPose();
    }

    private void drawHull(GuiGraphics g) {
        float s = Math.min(8, 49 / Math.max(1, data.radius()));
        List<Vec3> hull = data.hull();
        for (int i = 0; i + 7 < hull.size(); i += 8) for (int v = 0; v < 8; v++) {
            for (int bit = 1; bit <= 4; bit <<= 1) if ((v & bit) == 0) {
                float[] a = project(hull.get(i+v), s), b = project(hull.get(i+(v|bit)), s);
                line(g, a[0], a[1], b[0], b[1], LIGHT);
            }
        }
        double r = data.radius() * s;
        for (int plane = 0; plane < 3; plane++) for (int i = 0; i < 32; i++) {
            double a = i * Math.PI / 16, b = (i+1) * Math.PI / 16;
            Vec3 p = circle(plane, a, r), q = circle(plane, b, r);
            float[] u = project(p, 1), v = project(q, 1);
            line(g, u[0], u[1], v[0], v[1], 0xff477d78);
        }
        text(g, "HULL BOUNDS / FIELD", 290, 76, DIM);
    }

    private static Vec3 circle(int plane, double a, double r) {
        double x = Math.cos(a)*r, y = Math.sin(a)*r;
        return switch (plane) { case 0 -> new Vec3(x,y,0); case 1 -> new Vec3(x,0,y); default -> new Vec3(0,x,y); };
    }
    private static float[] project(Vec3 p, float scale) {
        return new float[]{441 + (float)((p.x-p.z)*0.7071*scale),
                135 + (float)(((p.x+p.z)*0.32-p.y*0.9)*scale)};
    }
    private void text(GuiGraphics g, String s, int x, int y, int color) { g.drawString(font, s, x, y, color, false); }
    private static void panel(GuiGraphics g, int x, int y, int w, int h) {
        g.fill(x, y, x+w, y+h, EDGE); g.fill(x+1, y+1, x+w-1, y+h-1, PANEL);
    }
    private void button(GuiGraphics g, int x, int y, int w, int h, String label) {
        panel(g, x, y, w, h);
        text(g, label, x + (w-font.width(label))/2, y+(h-8)/2, BRASS);
    }
    private static void line(GuiGraphics g, float x, float y, float x2, float y2, int color) {
        float dx = x2-x, dy = y2-y, length = (float)Math.hypot(dx, dy);
        if (length < 0.1f) return;
        g.pose().pushPose();
        g.pose().translate(x, y, 0);
        g.pose().mulPose(Axis.ZP.rotation((float)Math.atan2(dy, dx)));
        g.fill(0, 0, Math.max(1, (int)Math.ceil(length)), 1, color);
        g.pose().popPose();
    }

    @Override public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button != 0 || scale <= 0) return super.mouseClicked(mouseX, mouseY, button);
        double x = (mouseX-left)/scale, y = (mouseY-top)/scale;
        if (x >= MAP_X && x < MAP_X+240 && y >= MAP_Y && y < MAP_Y+240) {
            int tx = data.mapX() + (int)Math.round((x-MAP_X-120)*0.8);
            int tz = data.mapZ() + (int)Math.round((y-MAP_Y-120)*0.8);
            int col = Math.max(0, Math.min(24, Math.round((tx - data.mapX() + TerrainGrid.HALF) / (float)TerrainGrid.STEP)));
            int row = Math.max(0, Math.min(24, Math.round((tz - data.mapZ() + TerrainGrid.HALF) / (float)TerrainGrid.STEP)));
            short height = data.heights()[row * TerrainGrid.SIZE + col];
            target = new Vec3(tx, height == TerrainGrid.UNKNOWN ? target.y : height + 8, tz);
            status = height == TerrainGrid.UNKNOWN ? "Terrain unavailable. Set altitude manually." : "Destination selected";
        } else if (y >= 276 && y < 302 && x >= 282 && x < 392) {
            target = new Vec3(target.x, target.y + (x < 338 ? -8 : 8), target.z);
        } else if (y >= 314 && y < 344 && x >= 282 && x < 600) {
            double range = target.distanceTo(data.center());
            if (range < 8 || range > 256) status = "Destination must be 8–256 blocks from the field center";
            else if (data.charge() < 0.99f) status = "Charge an Armillary on this group first";
            else {
                status = "Checking destination...";
                request(true, data.mapX(), data.mapZ());
            }
        } else if (y >= 318 && y < 344 && x >= 20 && x < 260) {
            int dx = x < 78 ? -96 : x < 139 ? 96 : 0;
            int dz = x >= 139 ? (x < 200 ? -96 : 96) : 0;
            request(false, data.mapX()+dx, data.mapZ()+dz);
        }
        return true;
    }
}
