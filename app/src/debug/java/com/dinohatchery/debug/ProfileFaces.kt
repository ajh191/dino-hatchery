package com.dinohatchery.debug

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.dinohatchery.R
import com.dinohatchery.core.designsystem.DinoDimens
import com.dinohatchery.core.designsystem.DinoTheme
import com.dinohatchery.core.designsystem.component.DinoProfileImage
import com.dinohatchery.data.asset.DinosaurCatalogParser
import com.dinohatchery.domain.model.DinosaurSpecies

const val DEBUG_PROFILE_FACES_TAG = "debug_profile_faces"

/**
 * 30종 프로필 얼굴 격자 (FN-SYS-006, 디버그 메뉴·@Preview). 얼굴이 또렷한지, 주둥이가 테두리에 닿지 않는지 확인한다.
 * 한 공룡마다 상단 바 크기(44dp) · 격자 칸 크기(64dp) · 미획득 실루엣(44dp)을 나란히 보여 준다.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DebugProfileFaces(species: List<DinosaurSpecies>, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .testTag(DEBUG_PROFILE_FACES_TAG),
        verticalArrangement = Arrangement.spacedBy(DinoDimens.SpaceS),
    ) {
        Text(stringResource(R.string.debug_profile_section), style = MaterialTheme.typography.titleLarge)
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(DinoDimens.SpaceS),
            verticalArrangement = Arrangement.spacedBy(DinoDimens.SpaceS),
        ) {
            species.forEach { dino ->
                Column(modifier = Modifier.width(CellWidth), horizontalAlignment = Alignment.CenterHorizontally) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(DinoDimens.SpaceXS),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        DinoProfileImage(dino.id, dino.grade, size = SmallSize)
                        DinoProfileImage(dino.id, dino.grade, size = LargeSize)
                        DinoProfileImage(dino.id, dino.grade, size = SmallSize, locked = true)
                    }
                    Text(
                        text = dino.nameKo,
                        style = MaterialTheme.typography.labelSmall,
                        textAlign = TextAlign.Center,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

private val SmallSize = 44.dp
private val LargeSize = 64.dp
private val CellWidth = 160.dp

@Preview(showBackground = true, widthDp = 360, heightDp = 1500)
@Composable
private fun DebugProfileFacesPreview() {
    val assets = LocalContext.current.assets
    val species = remember {
        DinosaurCatalogParser.parse(assets.open("dinosaurs.json").bufferedReader().use { it.readText() })
    }
    DinoTheme { DebugProfileFaces(species, Modifier.padding(DinoDimens.SpaceS)) }
}
