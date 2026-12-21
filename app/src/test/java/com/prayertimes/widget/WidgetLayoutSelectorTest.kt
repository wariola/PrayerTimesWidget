package com.prayertimes.widget

import com.prayertimes.widget.widget.WidgetLayoutSelector
import com.prayertimes.widget.widget.WidgetLayoutVariant
import org.junit.Assert.assertEquals
import org.junit.Test

class WidgetLayoutSelectorTest {

    @Test
    fun selectsCompactForSmall2x2Widget() {
        assertEquals(WidgetLayoutVariant.COMPACT, WidgetLayoutSelector.select(160, 120))
    }

    @Test
    fun selectsCoverGridForZFold3OuterCoverDisplay() {
        // Galaxy Z Fold 3 outer cover screen (~320dp total width -> widget ~250-280dp wide)
        assertEquals(WidgetLayoutVariant.COVER_GRID, WidgetLayoutSelector.select(260, 130))
    }

    @Test
    fun selectsMediumStripForStandardPhone4x2() {
        assertEquals(WidgetLayoutVariant.MEDIUM_STRIP, WidgetLayoutSelector.select(340, 130))
    }

    @Test
    fun selectsWideUnfoldedForZFold3InnerMainDisplay() {
        // Galaxy Z Fold 3 unfolded inner display (~673-740dp total width -> wide widget >= 420dp)
        assertEquals(WidgetLayoutVariant.WIDE_UNFOLDED, WidgetLayoutSelector.select(480, 140))
    }

    @Test
    fun selectsLargeVerticalWhenTall() {
        assertEquals(WidgetLayoutVariant.LARGE_VERTICAL, WidgetLayoutSelector.select(320, 260))
    }

    @Test
    fun selectsTabletDashboardWhenBothWideAndTall() {
        assertEquals(WidgetLayoutVariant.TABLET_DASHBOARD, WidgetLayoutSelector.select(480, 220))
        assertEquals(WidgetLayoutVariant.TABLET_DASHBOARD, WidgetLayoutSelector.select(600, 320))
        assertEquals(WidgetLayoutVariant.TABLET_DASHBOARD, WidgetLayoutSelector.select(720, 360))
    }

    @Test
    fun keepsWideUnfoldedForWideShortTabletStrip() {
        assertEquals(WidgetLayoutVariant.WIDE_UNFOLDED, WidgetLayoutSelector.select(540, 160))
    }

    @Test
    fun keepsLargeVerticalForNarrowTallWidget() {
        assertEquals(WidgetLayoutVariant.LARGE_VERTICAL, WidgetLayoutSelector.select(400, 300))
    }
}
