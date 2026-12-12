package com.searchevo.miuix.data

import org.junit.Assert.assertEquals
import org.junit.Test

class SectionOrderPolicyTest {

    @Test
    fun orderedEnabledSearchSections_preserves_custom_order_and_omits_disabled() {
        val customOrder = listOf(
            SearchSectionType.CONTACTS,
            SearchSectionType.APPS,
            SearchSectionType.BROWSER,
            SearchSectionType.FILES,
            SearchSectionType.SHORTCUTS,
            SearchSectionType.SETTINGS,
            SearchSectionType.SMS,
        )
        val settings = UserSettings(
            sectionOrder = customOrder,
            disabledSections = setOf(SearchSectionType.FILES, SearchSectionType.SETTINGS),
            enableContactsSearch = true,
            enableSmsSearch = true,
        )

        assertEquals(
            listOf(
                SearchSectionType.CONTACTS,
                SearchSectionType.APPS,
                SearchSectionType.BROWSER,
                SearchSectionType.SHORTCUTS,
                SearchSectionType.SMS,
            ),
            settings.orderedEnabledSearchSections(),
        )
    }

    @Test
    fun orderedSearchFilterTabs_follows_section_order_and_respects_contacts_sms_toggles() {
        val customOrder = listOf(
            SearchSectionType.SHORTCUTS,
            SearchSectionType.CONTACTS,
            SearchSectionType.APPS,
            SearchSectionType.SMS,
            SearchSectionType.BROWSER,
            SearchSectionType.SETTINGS,
            SearchSectionType.FILES,
        )
        val settings = UserSettings(
            sectionOrder = customOrder,
            disabledSections = setOf(SearchSectionType.BROWSER),
            enableContactsSearch = false,
            enableSmsSearch = false,
        )

        assertEquals(
            listOf(
                SearchFilterTab.ALL,
                SearchFilterTab.SHORTCUTS,
                SearchFilterTab.APPS,
                SearchFilterTab.SETTINGS,
                SearchFilterTab.FILES,
            ),
            settings.orderedSearchFilterTabs(),
        )
    }
}
