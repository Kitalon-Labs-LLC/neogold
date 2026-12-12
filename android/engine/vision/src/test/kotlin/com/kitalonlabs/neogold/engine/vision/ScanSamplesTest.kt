package com.kitalonlabs.neogold.engine.vision

import com.google.common.truth.Truth.assertThat
import com.google.common.truth.Truth.assertWithMessage
import org.junit.Test
import java.io.File

/**
 * Guards the ArUco photos in testdata/scan-samples. The app's gallery screening runs the same quality gate, so every
 * committed sample must pass it; otherwise the file is not usable for trying a screening.
 */
class ScanSamplesTest {

    private val repoRoot: File
        get() {
            var dir: File? = File(".").canonicalFile
            while (dir != null) {
                if (File(dir, "card/spec/card-v1.json").exists()) return dir
                dir = dir.parentFile
            }
            error("repository root not found")
        }

    @Test
    fun everyScanSamplePassesTheQualityGate() {
        val dir = File(repoRoot, "testdata/scan-samples")
        val samples = dir.listFiles { file -> file.isFile && file.name.endsWith(".png") }
            ?.sortedBy { it.name }
            ?: emptyList()

        assertThat(samples).isNotEmpty()

        val engine = VisionEngine()
        for (file in samples) {
            val result = engine.processFrame(TestImageUtils.loadPngImage(file))
            println(
                "Scan sample ${file.name}: passed=${result.passed}, markers=${result.metrics.markersDetected}, " +
                    "failures=${result.failureReasons}"
            )
            assertWithMessage("Sample ${file.name} must pass the quality gate")
                .that(result.passed).isTrue()
            assertWithMessage("Sample ${file.name} must show all 4 corner markers")
                .that(result.metrics.markersDetected).isEqualTo(4)
            assertThat(result.canonicalImage).isNotNull()
        }
    }
}
