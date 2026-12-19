@file:OptIn(ExperimentalMaterial3Api::class)

package ha.homenative.feature.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import ha.homenative.core.domain.EntityFilter
import ha.homenative.core.domain.EntityQuickFilter
import ha.homenative.core.model.ConnectionState
import ha.homenative.feature.controls.EntityTile

@Composable
fun HomeScreen(
    viewModel: HomeViewModel,
    onOpenSettings: () -> Unit = {},
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val criteria by viewModel.criteria.collectAsStateWithLifecycle()
    val visibleEntities by viewModel.visibleEntities.collectAsStateWithLifecycle()
    val favoriteEntities = state.entities.filter { it.entityId in state.favorites }
    val domains = state.entities.map { it.domain }.distinct().sorted()

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("HA Native") },
                actions = {
                    IconButton(onClick = onOpenSettings) {
                        Icon(Icons.Default.Settings, contentDescription = "Paramètres")
                    }
                },
            )
        },
    ) { scaffoldPadding ->
        LazyColumn(
            modifier =
                Modifier
                    .fillMaxSize()
                    .padding(scaffoldPadding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            if (state.connection != ConnectionState.Authenticated) {
                item {
                    Card(
                        colors =
                            CardDefaults.cardColors(
                                containerColor = MaterialTheme.colorScheme.errorContainer,
                            ),
                    ) {
                        Text(
                            text = connectionMessage(state.connection),
                            modifier = Modifier.padding(12.dp),
                        )
                    }
                }
            }
            item {
                OutlinedTextField(
                    value = criteria.query,
                    onValueChange = viewModel::onQueryChange,
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    label = { Text("Recherche globale") },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                )
            }
            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    item {
                        FilterChip(
                            selected = criteria.quickFilter == EntityQuickFilter.ALL,
                            onClick = { viewModel.onQuickFilterChange(EntityQuickFilter.ALL) },
                            label = { Text("Tous") },
                        )
                    }
                    item {
                        FilterChip(
                            selected = criteria.quickFilter == EntityQuickFilter.LIGHTS_ON,
                            onClick = { viewModel.onQuickFilterChange(EntityQuickFilter.LIGHTS_ON) },
                            label = { Text("Lumières allumées") },
                        )
                    }
                    item {
                        FilterChip(
                            selected = criteria.quickFilter == EntityQuickFilter.COVERS_OPEN,
                            onClick = { viewModel.onQuickFilterChange(EntityQuickFilter.COVERS_OPEN) },
                            label = { Text("Volets ouverts") },
                        )
                    }
                    item {
                        FilterChip(
                            selected = criteria.favoritesOnly,
                            onClick = { viewModel.onFavoritesOnlyChange(!criteria.favoritesOnly) },
                            label = { Text("Favoris") },
                        )
                    }
                }
            }
            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    item {
                        FilterChip(
                            selected = criteria.domain == null,
                            onClick = { viewModel.onDomainSelected(null) },
                            label = { Text("Tous les domaines") },
                        )
                    }
                    items(domains) { domain ->
                        FilterChip(
                            selected = criteria.domain == domain,
                            onClick = { viewModel.onDomainSelected(domain) },
                            label = { Text(domain) },
                        )
                    }
                }
            }
            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    item {
                        FilterChip(
                            selected = criteria.areaId == null,
                            onClick = { viewModel.onAreaSelected(null) },
                            label = { Text("Toutes les zones") },
                        )
                    }
                    items(state.areas, key = { it.areaId }) { area ->
                        FilterChip(
                            selected = criteria.areaId == area.areaId,
                            onClick = { viewModel.onAreaSelected(area.areaId) },
                            label = { Text(area.name) },
                        )
                    }
                    item {
                        FilterChip(
                            selected = criteria.areaId == EntityFilter.UNASSIGNED_AREA_ID,
                            onClick = { viewModel.onAreaSelected(EntityFilter.UNASSIGNED_AREA_ID) },
                            label = { Text("Sans zone") },
                        )
                    }
                }
            }
            if (favoriteEntities.isNotEmpty()) {
                item {
                    Text("Favoris", style = MaterialTheme.typography.titleLarge)
                }
                items(favoriteEntities, key = { it.entityId }) { entity ->
                    EntityTile(
                        entity = entity,
                        isFavorite = true,
                        onToggleFavorite = { viewModel.toggleFavorite(entity.entityId) },
                        onAction = { action -> viewModel.onEntityAction(entity, action) },
                    )
                }
            }
            if (visibleEntities.isNotEmpty()) {
                item {
                    Text("Entités", style = MaterialTheme.typography.titleLarge)
                }
                items(visibleEntities, key = { it.entityId }) { entity ->
                    EntityTile(
                        entity = entity,
                        isFavorite = entity.entityId in state.favorites,
                        onToggleFavorite = { viewModel.toggleFavorite(entity.entityId) },
                        onAction = { action -> viewModel.onEntityAction(entity, action) },
                    )
                }
            } else {
                item {
                    Text("Aucune entité ne correspond aux filtres.")
                }
            }
        }
    }
}

private fun connectionMessage(state: ConnectionState): String =
    when (state) {
        ConnectionState.Authenticated -> "Connecté"
        ConnectionState.Connecting -> "Connexion en cours…"
        ConnectionState.Disconnected -> "Déconnecté"
        is ConnectionState.Error -> "Connexion perdue ; reconnexion…"
    }
