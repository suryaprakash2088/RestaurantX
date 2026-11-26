package com.example

import androidx.compose.ui.graphics.Color
import com.example.data.firebase.StarterCatalog
import com.example.domain.model.FulfillmentType
import com.example.domain.model.Order
import com.example.domain.model.OrderLineItem
import com.example.domain.model.SeatingPreference
import com.example.qr.TableQrAction
import com.example.qr.TableQrParser
import com.example.ui.theme.AppThemeMode
import com.example.ui.theme.RestaurantXLightColorScheme
import com.example.ui.viewmodel.CartViewModel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class FeatureVerificationTest {

    @Test
    fun `light theme matches blush pink and magenta reference palette`() {
        assertEquals(Color(0xFFEA1D72), RestaurantXLightColorScheme.primary)
        assertEquals(Color(0xFFFFF5F8), RestaurantXLightColorScheme.background)
        assertEquals(Color(0xFFFFFFFF), RestaurantXLightColorScheme.surface)
        assertEquals(AppThemeMode.LIGHT, AppThemeMode.fromRaw(null))
    }

    @Test
    fun `repeatOrder populates cart immediately with previous order items`() {
        val cartViewModel = CartViewModel()
        val previousOrder = Order(
            id = "order_101",
            orderNumber = "RX-901234",
            userId = "user_1",
            restaurantId = "rest_saffron_ember",
            restaurantName = "Saffron & Ember",
            fulfillmentType = "DELIVERY",
            grandTotal = 990.0,
            items = listOf(
                OrderLineItem(
                    menuItemId = "item_awadhi_biryani",
                    name = "Awadhi Saffron Dum Biryani",
                    quantity = 2,
                    unitPrice = 440.0,
                    lineTotal = 880.0,
                    variantName = "Regular Handi"
                )
            )
        )
        var navigated = false
        cartViewModel.repeatOrder(previousOrder, StarterCatalog.menuItems) {
            navigated = true
        }

        assertTrue(navigated)
        assertEquals(1, cartViewModel.items.value.size)
        assertEquals(2, cartViewModel.items.value.first().quantity)
        assertEquals("Awadhi Saffron Dum Biryani", cartViewModel.items.value.first().itemName)
        assertEquals("NON_VEG", cartViewModel.items.value.first().dietaryTag)
    }

    @Test
    fun `table QR parser resolves URI delimited and table code formats`() {
        val restaurants = StarterCatalog.restaurants
        val tables = StarterCatalog.diningTables

        val uriResolved = TableQrParser.parseAndResolve(
            "restaurantx://table/rest_saffron_ember/R-01?action=order",
            restaurants,
            tables
        )
        assertNotNull(uriResolved)
        assertEquals("rest_saffron_ember", uriResolved!!.restaurant.id)
        assertEquals("R-01", uriResolved.tableCode)
        assertEquals(SeatingPreference.ROOFTOP, uriResolved.seatingPreference)
        assertEquals(TableQrAction.ORDER, uriResolved.requestedAction)

        val delimitedResolved = TableQrParser.parseAndResolve(
            "TBL:rest_forno_vero:B-02:reserve",
            restaurants,
            tables
        )
        assertNotNull(delimitedResolved)
        assertEquals("rest_forno_vero", delimitedResolved!!.restaurant.id)
        assertEquals("B-02", delimitedResolved.tableCode)
        assertEquals(SeatingPreference.BOOTH, delimitedResolved.seatingPreference)
        assertEquals(TableQrAction.RESERVE, delimitedResolved.requestedAction)

        val shortCodeResolved = TableQrParser.parseAndResolve("T-01", restaurants, tables)
        assertNotNull(shortCodeResolved)
        assertEquals("T-01", shortCodeResolved!!.tableCode)
        assertEquals(TableQrAction.AUTO, shortCodeResolved.requestedAction)
    }

    @Test
    fun `setTableOrderContext switches fulfillment to DINE_IN`() {
        val cartViewModel = CartViewModel()
        cartViewModel.setTableOrderContext("rest_saffron_ember", "Saffron & Ember", "R-01", "Rooftop Patio")
        assertEquals(FulfillmentType.DINE_IN, cartViewModel.fulfillmentType.value)
        assertEquals("R-01", cartViewModel.activeTableContext.value?.tableCode)
    }
}
