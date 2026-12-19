package ha.homenative.app.widget

import android.content.Context
import android.content.Intent
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.action.actionStartActivity
import androidx.glance.appwidget.provideContent
import androidx.glance.layout.Column
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.padding
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import ha.homenative.app.MainActivity
import ha.homenative.core.domain.HomeAssistantRepository
import kotlinx.coroutines.flow.first
import org.koin.core.context.GlobalContext

class FavoriteWidget : GlanceAppWidget() {
    override suspend fun provideGlance(
        context: Context,
        glanceId: GlanceId,
    ) {
        val repository = GlobalContext.get().get<HomeAssistantRepository>()
        val entries = FavoriteWidgetMapper.map(repository.state.first())
        provideContent {
            Column(
                modifier =
                    GlanceModifier
                        .fillMaxSize()
                        .padding(12.dp)
                        .clickable(actionStartActivity(Intent(context, MainActivity::class.java))),
            ) {
                Text(
                    text = "Favoris HA",
                    style =
                        TextStyle(
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold,
                        ),
                )
                if (entries.isEmpty()) {
                    Text("Aucun favori")
                }
                entries.take(6).forEach { entry ->
                    Text("${entry.name} : ${entry.state}")
                }
            }
        }
    }
}

class FavoriteWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = FavoriteWidget()
}
