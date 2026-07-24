import Toybox.Application;
import Toybox.Lang;
import Toybox.WatchUi;
import Toybox.Communications;
import Toybox.Application.Storage;
import Toybox.Time;
import Toybox.Attention;

class glucoseDataFieldApp extends Application.AppBase {

    function initialize() {
        AppBase.initialize();
    }

    function onStart(state as Dictionary?) as Void {
        Communications.registerForPhoneAppMessages(method(:onPhoneMessage));
    }

    function onStop(state as Dictionary?) as Void {
    }

    function getInitialView() as [Views] or [Views, InputDelegates] {
        return [ new glucoseDataFieldView() ];
    }

    // Обработка сообщений с телефона
    function onPhoneMessage(msg as Communications.PhoneAppMessage) as Void {
        var data = msg.data;

        if (data != null && data instanceof Dictionary) {
            var glucoseValue = data.get("glucose");

            if (glucoseValue != null) {
                var newGlucose = glucoseValue.toString();
                var prev = Storage.getValue("glucose");

                // Сохраняем предыдущее значение
                if (prev != null) {
                    Storage.setValue("prevGlucose", prev);
                }

                // Сохраняем новое значение и время
                Storage.setValue("glucose", newGlucose);
                Storage.setValue("lastUpdate", Time.now().value());

                // === ВИБРАЦИЯ ТОЛЬКО ПРИ НОВОМ ЗНАЧЕНИИ ===
                if (prev != null) {
                    var current = newGlucose.toFloat();
                    var previous = prev.toString().toFloat();
                    var delta = current - previous;

                    checkAndVibrate(current, delta);
                }
            }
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

        // 5. Глюкоза < 4.3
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
}

function getApp() as glucoseDataFieldApp {
    return Application.getApp() as glucoseDataFieldApp;
}