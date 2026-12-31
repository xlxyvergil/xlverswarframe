package com.xlxyvergil.xlverswarframe.client;

import com.xlxyvergil.xlverswarframe.client.EntryPosition.Panel;
import com.xlxyvergil.xlverswarframe.client.EntryPosition.Point;

public final class EntryPositionSmoke {
    private static void check(boolean condition) { if (!condition) throw new AssertionError("entry position"); }
    public static void run() {
        var pos = new EntryPosition();
        Panel panel = new Panel(100, 70, 380, 310);
        check(pos.display(panel).equals(new Point(178, 72)));
        pos.begin(panel, 181, 77);
        pos.move(panel, 201, 90);
        check(pos.dragging() && pos.display(panel).equals(new Point(198, 85)));
        pos.cancel();
        check(!pos.dragging() && pos.release(panel, 201, 90) == null);
        check(pos.display(panel).equals(new Point(178, 72)));
        pos.begin(panel, 181, 77);
        check(pos.release(panel, 201, 90).equals(new Point(20, 13)));
        check(pos.release(panel, 201, 90) == null);
        check(pos.display(new Panel(150, 50, 400, 250)).equals(new Point(248, 65)));
        check(pos.display(new Panel(10, 5, 110, 35)).equals(new Point(94, 19)));
        check(pos.display(panel).equals(new Point(198, 85)));
        pos.begin(panel, 198, 85);
        check(pos.release(panel, -90, 420).equals(new Point(-178, 222)));
        check(pos.display(panel).equals(new Point(0, 294)));
        for (String s : new String[]{null, "abc", "Infinity", "NaN", "-1.5", "16385", "-16385", "99999999999999"})
            check(EntryPosition.parse(s) == 0);
        check(EntryPosition.parse("-34") == -34);
        System.out.println("EntryPositionSmoke passed");
    }
}
