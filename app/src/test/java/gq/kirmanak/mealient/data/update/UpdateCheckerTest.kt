package gq.kirmanak.mealient.data.update

import com.google.common.truth.Truth.assertThat
import org.junit.Test

class UpdateCheckerTest {

    @Test
    fun `newer patch version is detected`() {
        assertThat(UpdateChecker.isNewer("0.4.13-mealie3", "0.4.12-mealie3")).isTrue()
    }

    @Test
    fun `tag with v prefix is handled`() {
        assertThat(UpdateChecker.isNewer("v0.5.0-mealie3", "0.4.12-mealie3")).isTrue()
    }

    @Test
    fun `same version is not newer`() {
        assertThat(UpdateChecker.isNewer("0.4.13-mealie3", "0.4.13-mealie3")).isFalse()
    }

    @Test
    fun `older version is not newer`() {
        assertThat(UpdateChecker.isNewer("0.4.9-mealie3", "0.4.12-mealie3")).isFalse()
    }

    @Test
    fun `numbers are compared numerically`() {
        assertThat(UpdateChecker.isNewer("0.4.100", "0.4.99")).isTrue()
    }

    @Test
    fun `garbage is never newer`() {
        assertThat(UpdateChecker.isNewer("latest", "0.4.12")).isFalse()
    }
}

@org.junit.runner.RunWith(org.robolectric.RobolectricTestRunner::class)
@org.robolectric.annotation.Config(application = android.app.Application::class, sdk = [34])
class UpdateCheckerParseTest {

    private val json = """
        {"html_url":"https://github.com/flockinger/Mealient/releases/tag/v0.4.13-mealie3",
         "tag_name":"v0.4.13-mealie3","draft":false,"prerelease":false,
         "assets":[{"name":"Mealient-0.4.13-mealie3.apk",
           "browser_download_url":"https://github.com/flockinger/Mealient/releases/download/v0.4.13-mealie3/Mealient-0.4.13-mealie3.apk"}]}
    """.trimIndent()

    @Test
    fun `newer release returns apk link`() {
        val info = UpdateChecker.parseRelease(json, "0.4.12-mealie3")
        assertThat(info?.version).isEqualTo("0.4.13-mealie3")
        assertThat(info?.downloadUrl).endsWith("Mealient-0.4.13-mealie3.apk")
    }

    @Test
    fun `same release returns null`() {
        assertThat(UpdateChecker.parseRelease(json, "0.4.13-mealie3")).isNull()
    }
}
