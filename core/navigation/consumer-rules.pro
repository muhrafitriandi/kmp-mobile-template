# Route names are the crash report's breadcrumbs ("Screen: ArticlesRoute.Detail"). Renamed, they would read "a" or nothing.
# They are no secret: the serializers that save the back stack hold the same names as text.
-keepnames class * implements com.yandey.kmplate.core.navigation.NavRoute