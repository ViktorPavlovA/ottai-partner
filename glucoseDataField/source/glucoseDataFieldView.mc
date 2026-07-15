import Toybox.Activity;
import Toybox.Lang;
import Toybox.WatchUi;
import Toybox.Application.Storage;

class glucoseDataFieldView extends WatchUi.SimpleDataField {

    function initialize() {
        SimpleDataField.initialize();
        label = "Глюкоза";
    }


    function compute(info as Activity.Info) {
        var glucose = Storage.getValue("glucose");

        if (glucose == null) {
            return "--";
        }

        return glucose.toString();
    }
}