import Toybox.Application;
import Toybox.Lang;
import Toybox.WatchUi;
import Toybox.Communications;

class glucoseDataFieldApp extends Application.AppBase {

    function initialize() {
        AppBase.initialize();
    }

    function onStart(state as Dictionary?) as Void {
        // Регистрируем приём сообщений с телефона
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
            var glucose = data.get("glucose");
            if (glucose != null) {
                Application.Storage.setValue("glucose", glucose.toString());
                Application.Storage.setValue("lastUpdate", Time.now().value());
            }
        }
    }
}

function getApp() as glucoseDataFieldApp {
    return Application.getApp() as glucoseDataFieldApp;
}