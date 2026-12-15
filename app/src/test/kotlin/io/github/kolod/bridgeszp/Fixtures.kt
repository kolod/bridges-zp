package io.github.kolod.bridgeszp

object Fixtures {
    /** GET /hub/api/traffic/locations as served on 2026-12-15. */
    const val LIVE = """{"widgetStatus":"Перекрито","items":[{"id":1,"location":"ДніпроГЕС","statusId":1,"status":"рух перекрито","direction":null,"detourDescription":null,"comm":null,"updateDate":"10.12.2026 13:16"},{"id":2,"location":"Арковий міст","statusId":3,"status":"рух відкрито","direction":null,"detourDescription":null,"comm":null,"updateDate":"15.12.2026 09:28"},{"id":5,"location":"Балковий міст","statusId":3,"status":"рух відкрито","direction":null,"detourDescription":null,"comm":null,"updateDate":"15.12.2026 09:28"},{"id":3,"location":"Вантовий міст","statusId":3,"status":"рух відкрито","direction":null,"detourDescription":null,"comm":null,"updateDate":"15.12.2026 09:28"},{"id":4,"location":"Міст ім. Преображенського","statusId":3,"status":"рух відкрито","direction":null,"detourDescription":null,"comm":null,"updateDate":"15.12.2026 09:28"}]}"""

    val ARCH_CLOSED = LIVE.replace(
        """"location":"Арковий міст","statusId":3,"status":"рух відкрито"""",
        """"location":"Арковий міст","statusId":1,"status":"рух перекрито"""",
    )
}
