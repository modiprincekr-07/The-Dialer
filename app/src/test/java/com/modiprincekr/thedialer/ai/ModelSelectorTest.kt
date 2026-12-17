package com.modiprincekr.thedialer.ai

import com.modiprincekr.thedialer.ai.inference.ModelSelector
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ModelSelectorTest {

    @Test
    fun budget4GbPrefersTinyQwenAndNeverSelectsNeedleHelper() {
        val profile4Gb = DeviceAiProfile(
            totalRamGb = 3.8,
            availableRamGb = 1.4,
            tier = RamTier.BUDGET_4GB,
            tierLabel = RamTier.BUDGET_4GB.label,
            recommendedModelIds = listOf("qwen2.5-0.5b-instruct"),
            maxConcurrentModels = 1,
            idleUnloadMs = 25_000L,
            allowBackgroundClassification = false,
            allowChainedFlows = false,
            isArm64Abi = true,
            canRunInferenceNow = true
        )
        val selected = ModelSelector.selectBestConversationalSpec(profile4Gb)
        assertNotNull(selected)
        assertEquals("qwen2.5-0.5b-instruct", selected!!.id)
        assertFalse(selected.isInternalHelper)
        assertTrue(selected.sizeMb >= 50.0)
    }

    @Test
    fun mid8GbSelectsQwen15BAndRespectsThermalContextDowngrade() {
        val profile8GbCool = DeviceAiProfile(
            totalRamGb = 7.6,
            availableRamGb = 3.1,
            tier = RamTier.MID_8GB,
            tierLabel = RamTier.MID_8GB.label,
            recommendedModelIds = listOf("qwen2.5-1.5b-instruct"),
            maxConcurrentModels = 1,
            idleUnloadMs = 60_000L,
            allowBackgroundClassification = true,
            allowChainedFlows = false,
            isArm64Abi = true,
            canRunInferenceNow = true,
            cpuCores = 8,
            thermalLevel = 0
        )
        val spec = ModelSelector.selectBestConversationalSpec(profile8GbCool)
        assertEquals("qwen2.5-1.5b-instruct", spec!!.id)

        val coolCfg = ModelSelector.computeAdaptiveLlamaConfig(profile8GbCool, oomDowngradeSteps = 0)
        assertEquals(2048, coolCfg.nCtx)

        val hotOrOomCfg = ModelSelector.computeAdaptiveLlamaConfig(
            profile8GbCool.copy(thermalLevel = 2),
            oomDowngradeSteps = 2
        )
        assertEquals(512, hotOrOomCfg.nCtx)
        assertEquals(2, hotOrOomCfg.nThreads)
    }
}
