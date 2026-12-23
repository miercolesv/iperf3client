package com.coding.iperf3client.data

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.coding.iperf3client.iperf.IntervalSample
import com.coding.iperf3client.iperf.TestConfig
import com.coding.iperf3client.iperf.TestSummary

/** A test that delivered figures, whether it ran to its end or was stopped by hand. */
@Entity(tableName = "test_results")
data class TestResult(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val startedAtMillis: Long,
    val config: TestConfig,
    val summary: TestSummary,
    val samples: List<IntervalSample>,
    val stoppedEarly: Boolean,
)
