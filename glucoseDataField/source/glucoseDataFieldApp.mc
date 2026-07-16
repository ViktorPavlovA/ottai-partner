import Toybox.Application;
import Toybox.Lang;
import Toybox.WatchUi;
import Toybox.Communications;
import Toybox.Application.Storage;
import Toybox.Time;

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
                // Сохраняем предыдущее значение для расчёта тренда
                var prev = Storage.getValue("glucose");
                if (prev != null) {
                    Storage.setValue("prevGlucose", prev);
                }

                // Сохраняем новое значение и время
                Storage.setValue("glucose", glucoseValue.toString());
                Storage.setValue("lastUpdate", Time.now().value());
            }
        }
    }
}

function getApp() as glucoseDataFieldApp {
    return Application.getApp() as glucoseDataFieldApp;
}