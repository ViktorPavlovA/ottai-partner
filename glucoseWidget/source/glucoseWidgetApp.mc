import Toybox.Application;
import Toybox.Lang;
import Toybox.WatchUi;
import Toybox.Communications;

class glucoseWidgetApp extends Application.AppBase {

    function initialize() {
        AppBase.initialize();
        Communications.registerForPhoneAppMessages(method(:onPhoneMessage));
    }

    function onPhoneMessage(msg as Communications.PhoneAppMessage) as Void {
        var data = msg.data;
        if (data != null && data instanceof Dictionary) {
            if (data.hasKey("glucose")) {
                Application.Storage.setValue("glucose", data["glucose"] as String);
                Application.Storage.setValue("lastUpdate", Time.now().value());
                WatchUi.requestUpdate();
            }
        }
    }

    function getInitialView() as [Views] or [Views, InputDelegates] {
        return [ new glucoseWidgetView() ];
    }
}

function getApp() as glucoseWidgetApp {
    return Application.getApp() as glucoseWidgetApp;
}
