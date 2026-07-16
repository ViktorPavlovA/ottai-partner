import Toybox.Activity;
import Toybox.Graphics;
import Toybox.Lang;
import Toybox.WatchUi;
import Toybox.Application.Storage;
import Toybox.Time;
import Toybox.Attention;

class glucoseDataFieldView extends WatchUi.DataField {

    function initialize() {
        DataField.initialize();
    }

    function compute(info as Activity.Info) as Null {
        return null;
    }

    function onUpdate(dc as Graphics.Dc) as Void {
        dc.setColor(Graphics.COLOR_BLACK, Graphics.COLOR_BLACK);
        dc.clear();

        // === Получаем данные безопасно ===
        var glucoseValue = Storage.getValue("glucose");
        var glucose = (glucoseValue != null) ? glucoseValue.toString() : "--";

        var lastUpdateValue = Storage.getValue("lastUpdate");
        var lastUpdate = (lastUpdateValue != null) ? lastUpdateValue as Number : null;

        var prevGlucoseValue = Storage.getValue("prevGlucose");
        var prevGlucose = (prevGlucoseValue != null) ? prevGlucoseValue.toString() : null;

        var width = dc.getWidth();
        var height = dc.getHeight();

        // === Большое значение глюкозы ===
        dc.setColor(Graphics.COLOR_WHITE, Graphics.COLOR_TRANSPARENT);
        dc.drawText(width / 2, height / 3, Graphics.FONT_NUMBER_HOT, glucose,
                    Graphics.TEXT_JUSTIFY_CENTER | Graphics.TEXT_JUSTIFY_VCENTER);

        dc.setColor(Graphics.COLOR_WHITE, Graphics.COLOR_TRANSPARENT);
        dc.drawText(width / 2, height / 15, Graphics.FONT_SMALL, "Glucose",
                    Graphics.TEXT_JUSTIFY_CENTER);

        // === Стрелка тренда + Вибрация ===
        if (prevGlucose != null && glucose != "--") {
            var current = glucose.toFloat();
            var previous = prevGlucose.toFloat();
            var delta = current - previous;

            var arrow = getTrendArrow(delta);
            var arrowColor = getTrendColor(delta);

            // === ВИБРАЦИЯ ===
            checkAndVibrate(current, delta);

            dc.setColor(arrowColor, Graphics.COLOR_TRANSPARENT);
            dc.drawText(width / 2, height / 3 + height / 5, Graphics.FONT_SYSTEM_LARGE, arrow,
                        Graphics.TEXT_JUSTIFY_CENTER | Graphics.TEXT_JUSTIFY_VCENTER);
        }

        // === Время последнего обновления ===
        if (lastUpdate != null) {
            var minutesAgo = (Time.now().value() - lastUpdate) / 60;
            var timeText = minutesAgo.toNumber() + " min ago";

            dc.setColor(Graphics.COLOR_LT_GRAY, Graphics.COLOR_TRANSPARENT);
            dc.drawText(width / 2, height - height / 3, Graphics.FONT_XTINY, timeText,
                        Graphics.TEXT_JUSTIFY_CENTER);
        }
    }

    // ==================== ВИБРАЦИЯ ====================
    function checkAndVibrate(glucose as Float, delta as Float) as Void {
        var shouldVibrate = false;

        // 1. Глюкоза ≤ 7.5 и резкое понижение
        if (glucose <= 7.5) {
            if ((delta < -0.5 && delta >= -0.8) || (delta < -0.8)) {
                shouldVibrate = true;
            }
        }

        // 2. Глюкоза < 6.0 и умеренное понижение
        if (glucose < 6.0) {
            if (delta <= -0.3 && delta >= -0.5) {
                shouldVibrate = true;
            }
        }

        // 3. Глюкоза > 13 и повышение
        if (glucose > 13) {
            if ((delta >= 0.3 && delta <= 0.5) || 
                (delta > 0.5 && delta <= 0.8) || 
                (delta > 0.8)) {
                shouldVibrate = true;
            }
        }

        // 4. Глюкоза > 14 — вибрация при любом тренде
        if (glucose > 14) {
            shouldVibrate = true;
        }
        if (glucose < 4.3) {
            shouldVibrate = true;
        }

        if (shouldVibrate) {
            triggerVibration();
        }
    }

    function triggerVibration() as Void {
        Attention.vibrate([
            new Attention.VibeProfile(80, 250),
            new Attention.VibeProfile(60, 150)
        ]);
    }

    // ==================== Стрелки тренда ====================
    function getTrendArrow(delta as Float) as String {
        if (delta >= 0 && delta < 0.3)        { return "→"; }
        if (delta >= 0.3 && delta <= 0.5)     { return "↗"; }
        if (delta > 0.5 && delta <= 0.8)      { return "↑"; }
        if (delta > 0.8)                      { return "↑↑"; }

        if (delta <= -0.3 && delta >= -0.5)   { return "↘"; }
        if (delta < -0.5 && delta >= -0.8)    { return "↓"; }
        if (delta < -0.8)                     { return "↓↓"; }

        return "→";
    }

    function getTrendColor(delta as Float) as Number {
        if (delta > 0) {
            return Graphics.COLOR_RED;
        } else if (delta < 0) {
            return Graphics.COLOR_BLUE;
        } else {
            return Graphics.COLOR_GREEN;
        }
    }
}