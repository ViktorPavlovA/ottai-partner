import Toybox.Graphics;
import Toybox.WatchUi;
import Toybox.Application.Storage;
import Toybox.Lang;
import Toybox.Time;
import Toybox.Time.Gregorian;

class glucoseWidgetView extends WatchUi.View {

    function initialize() {
        View.initialize();
    }

    function onUpdate(dc as Dc) as Void {
        dc.setColor(Graphics.COLOR_WHITE, Graphics.COLOR_BLACK);
        dc.clear();

        var glucoseValue = Storage.getValue("glucose");
        var glucose = glucoseValue != null ? glucoseValue as String : "--";

        var lastUpdateValue = Storage.getValue("lastUpdate");
        var lastUpdateTs = lastUpdateValue != null ? lastUpdateValue as Number : null;

        var width = dc.getWidth();
        var height = dc.getHeight();

        // Большая цифра глюкозы
        dc.setColor(Graphics.COLOR_WHITE, Graphics.COLOR_TRANSPARENT);
        dc.drawText(width / 2, height / 2 - 30, Graphics.FONT_LARGE, glucose, 
                    Graphics.TEXT_JUSTIFY_CENTER | Graphics.TEXT_JUSTIFY_VCENTER);

        // Единица измерения
        dc.setColor(Graphics.COLOR_LT_GRAY, Graphics.COLOR_TRANSPARENT);
        dc.drawText(width / 2, height / 2 + 25, Graphics.FONT_MEDIUM, "mmol/L", 
                    Graphics.TEXT_JUSTIFY_CENTER);

        // Время последнего обновления
        if (lastUpdateTs != null) {
            var moment = new Time.Moment(lastUpdateTs);
            var info = Gregorian.info(moment, Time.FORMAT_SHORT);
            var timeStr = info.hour.format("%02d") + ":" + info.min.format("%02d");

            dc.setColor(Graphics.COLOR_DK_GRAY, Graphics.COLOR_TRANSPARENT);
            dc.drawText(width / 2, height - height / 3.5, Graphics.FONT_XTINY, 
                        "update in " + timeStr, Graphics.TEXT_JUSTIFY_CENTER);
        } else {
            dc.setColor(Graphics.COLOR_DK_GRAY, Graphics.COLOR_TRANSPARENT);
            dc.drawText(width / 2, height - height / 3.5, Graphics.FONT_XTINY, 
                        "await data from phone...", Graphics.TEXT_JUSTIFY_CENTER);
        }
    }
}