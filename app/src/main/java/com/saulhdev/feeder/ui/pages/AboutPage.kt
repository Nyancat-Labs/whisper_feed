/*
 * This file is part of Neo Feed
 * Copyright (c) 2022   Neo Feed Team
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as
 * published by the Free Software Foundation, either version 3 of the
 * License, or (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program.  If not, see <https://www.gnu.org/licenses/>.
 */


package com.saulhdev.feeder.ui.pages


import com.saulhdev.feeder.ui.theme.SEGMENT_GAP
import androidx.core.graphics.createBitmap
import androidx.compose.ui.platform.LocalResources
import android.content.ActivityNotFoundException
import android.graphics.Canvas
import androidx.annotation.StringRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.content.res.ResourcesCompat
import coil.annotation.ExperimentalCoilApi
import com.saulhdev.feeder.BuildConfig
import com.saulhdev.feeder.R
import com.saulhdev.feeder.utils.extensions.launchView
import com.saulhdev.feeder.ui.navigation.PageItem
import com.saulhdev.feeder.ui.components.ContributorRow
import com.saulhdev.feeder.ui.icons.phosphor.PencilSimple
import com.saulhdev.feeder.ui.icons.phosphor.HeartStraight
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.foundation.layout.height
import com.saulhdev.feeder.ui.components.LinkItem
import com.saulhdev.feeder.ui.components.BasePreference
import com.saulhdev.feeder.ui.components.PreferenceIcon
import com.saulhdev.feeder.ui.icons.phosphor.EnvelopeSimple
import com.saulhdev.feeder.ui.navigation.LocalNavController
import com.saulhdev.feeder.ui.navigation.NavRoute
import com.saulhdev.feeder.ui.navigation.SettingsSectionName
import com.saulhdev.feeder.ui.components.PagePreference
import com.saulhdev.feeder.ui.components.PreferenceGroupHeading
import com.saulhdev.feeder.ui.components.ViewWithActionBar
import com.saulhdev.feeder.ui.icons.Phosphor
import com.saulhdev.feeder.ui.icons.phosphor.Browser
import com.saulhdev.feeder.ui.icons.phosphor.Info
import com.saulhdev.feeder.ui.icons.phosphor.EyeSlash
import com.saulhdev.feeder.ui.icons.phosphor.BracketsSquare
import com.saulhdev.feeder.ui.icons.phosphor.GithubLogo
import com.saulhdev.feeder.ui.icons.phosphor.Megaphone
import com.saulhdev.feeder.utils.UpdateCheck
import com.saulhdev.feeder.manager.update.UpdateCheckWorker
import com.saulhdev.feeder.data.content.FeedPreferences
import com.saulhdev.feeder.ui.components.SwitchPreference
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import org.koin.compose.koinInject

@OptIn(ExperimentalCoilApi::class)
@Composable
fun AboutPage() {
    val title = stringResource(id = R.string.title_about)
    val context = LocalContext.current
    val navController = LocalNavController.current
    val isGitHubInstall = remember { UpdateCheckWorker.isGitHubInstall(context) }
    ViewWithActionBar(
        title = title,
        largeTitle = true,
    ) { paddingValues ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues),
            verticalArrangement = Arrangement.spacedBy(SEGMENT_GAP),
            // 16 at the sides, as on every page (stage 2). It was 8 here, with
            // some cards adding their own 8 and others not, which is the
            // uneven width the owner saw on 19 October.
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
        ) {
            item {
                // Full width, like the cards under it; 4dp of padding here
                // set it in from them (review 31).
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            MaterialTheme.colorScheme.surfaceContainerHighest,
                            MaterialTheme.shapes.extraLarge
                        )
                        .clip(MaterialTheme.shapes.extraLarge),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    ListItem(
                        modifier = Modifier.fillMaxWidth(),
                        colors = ListItemDefaults.colors(
                            containerColor = Color.Transparent,
                        ),
                        leadingContent = {
                            ResourcesCompat.getDrawable(
                                LocalResources.current,
                                R.mipmap.ic_launcher,
                                LocalContext.current.theme
                            )?.let { drawable ->
                                val bitmap = createBitmap(drawable.intrinsicWidth, drawable.intrinsicHeight)
                                val canvas = Canvas(bitmap)
                                drawable.setBounds(0, 0, canvas.width, canvas.height)
                                drawable.draw(canvas)
                                Image(
                                    bitmap = bitmap.asImageBitmap(),
                                    contentDescription = null,
                                    modifier = Modifier
                                        .requiredSize(84.dp)
                                        .clip(MaterialTheme.shapes.large)
                                )
                            }
                        },
                        headlineContent = {
                            Text(
                                text = stringResource(id = R.string.app_name),
                                style = MaterialTheme.typography.headlineMedium,
                                color = MaterialTheme.colorScheme.primary,
                                // No decorative face here. This was drawing
                                // the app's own name in a display font
                                // inherited from upstream, which is not the
                                // wordmark, does not match a single other
                                // screen, and rendered "Whisper" as something
                                // the brand board would not recognise.
                            )
                        },
                        supportingContent = {
                            Column {
                                Text(
                                    // "Version 1.0.5-2e413f0 (build 6)": no colon, no
                                    // spaces inside the brackets (review 35).
                                    text = stringResource(
                                        R.string.about_version_line,
                                        BuildConfig.VERSION_NAME,
                                        BuildConfig.VERSION_CODE,
                                    ),
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    // A break allowed after each dot only: at
                                    // larger text on a narrow phone it split
                                    // as "whisper.de / v" (Szept 758).
                                    text = BuildConfig.APPLICATION_ID.replace(".", ".\u200B"),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                // Who is answerable for the app, which until
                                // now appeared nowhere in it. The contributor
                                // rows below name the people who wrote it;
                                // this names the party the privacy notice
                                // makes the data controller.
                                Text(
                                    text = stringResource(id = R.string.about_publisher),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    )

                    // Wrapped, not scrolled sideways: in a row that ran off
                    // the screen only the first three links were ever seen,
                    // and the website was the fourth.
                    // Centred, inside the card's own margin; they sat hard
                    // against its left edge (review 30).
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 16.dp, end = 16.dp, bottom = 16.dp),
                    ) {
                        links.forEach { link ->
                            LinkItem(
                                icon = link.icon,
                                label = stringResource(id = link.labelResId),
                                url = link.url,
                            )
                        }
                    }
                }
            }
            // Contact, second on the page and labelled as such. Google
            // Play's News policy asks for a clearly named contact section in
            // the app with an email address, and turned 1.0.2 down for want
            // of one: the website link was there, the address was not.
            item {
                PreferenceGroupHeading(heading = stringResource(id = R.string.about_contact), insideMargin = true)
            }
            // Three rows in the same joined group as Settings, each with an
            // icon (review 61), straight under the heading like every other
            // section: the intro paragraph above them looked lost on its own
            // and said what the rows already say (owner, 25 November). The
            // Website row went: the header already has the nyancatlabs.com
            // pill (review 33). Rows in one group also end the uneven gaps of
            // the old plain text (review 34).
            itemsIndexed(contactRows) { i, row ->
                BasePreference(
                    titleId = row.titleId,
                    summary = row.summary ?: stringResource(row.summaryId),
                    index = i,
                    groupSize = contactRows.size,
                    startWidget = {
                        PreferenceIcon(icon = row.icon, contentDescription = null)
                    },
                    onClick = {
                        when {
                            row.route != null -> navController.navigate(row.route)
                            row.url != null -> context.launchView(row.url)
                        }
                    },
                )
            }
            // Only for a copy installed from GitHub by hand. Play and F-Droid
            // say when there is an update; see UpdateCheck.
            if (isGitHubInstall) {
                item {
                    PreferenceGroupHeading(heading = stringResource(id = R.string.about_updates), insideMargin = true)
                }
                item {
                    UpdateCheckRows()
                }
            }
            item {
                PreferenceGroupHeading(heading = stringResource(id = R.string.about_whisper_team), insideMargin = true)
            }
            itemsIndexed(whisperTeam) { i, it ->
                ContributorRow(
                    nameId = it.name,
                    roleId = it.descriptionRes,
                    photo = it.photo,
                    url = it.webpage,
                    index = i,
                    groupSize = whisperTeam.size
                )
            }
            item {
                PreferenceGroupHeading(heading = stringResource(id = R.string.about_support), insideMargin = true)
            }
            item {
                Card(
                    shape = MaterialTheme.shapes.large,
                    // The container every list group uses; these two were a
                    // lighter tint than the rows beside them (review 37).
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                    ),
                    modifier = Modifier
                        .fillMaxWidth(),
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(
                            text = stringResource(R.string.about_support_summary),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        LinkItem(
                            icon = Phosphor.HeartStraight,
                            // Says what the tap does and where it goes; the
                            // heading above already says "Support Whisper"
                            // (review 38).
                            label = stringResource(R.string.about_support_button),
                            url = SUPPORT_URL,
                        )
                    }
                }
            }
            item {
                PreferenceGroupHeading(heading = stringResource(id = R.string.about_team), insideMargin = true)
            }
            itemsIndexed(contributors + projects) { i, it ->
                ContributorRow(
                    nameId = it.name,
                    roleId = it.descriptionRes,
                    photo = it.photo,
                    url = it.webpage,
                    index = i,
                    groupSize = contributors.size + projects.size
                )
            }
            item {
                PreferenceGroupHeading(heading = stringResource(id = R.string.about_build_information), insideMargin = true)
            }
            itemsIndexed(listOf(PageItem.AboutLicense, PageItem.AboutChangelog)) { i, it ->
                PagePreference(
                    titleId = it.titleId,
                    icon = it.icon,
                    route = it.route,
                    index = i,
                    groupSize = 2
                )
            }
        }
    }
}


/**
 * The switch, and once GitHub has answered with something newer, a line
 * saying so that opens the release page.
 */
@Composable
private fun UpdateCheckRows(prefs: FeedPreferences = koinInject()) {
    val context = LocalContext.current
    val latest by prefs.latestRelease.get().collectAsState(initial = "")
    val checking by prefs.checkForUpdates.get().collectAsState(initial = false)
    Column {
        SwitchPreference(
            pref = prefs.checkForUpdates,
            index = 0,
            groupSize = 1,
            onCheckedChange = { on ->
                UpdateCheckWorker.schedule(context, on)
                if (on) UpdateCheckWorker.checkNow(context)
            },
        )
        if (checking && UpdateCheck.isNewer(latest, BuildConfig.VERSION_NAME)) {
            Spacer(modifier = Modifier.height(8.dp))
            Card(
                shape = MaterialTheme.shapes.large,
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                ),
                onClick = { context.launchView(UpdateCheck.releasePage(latest)) },
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = stringResource(R.string.update_available, latest.removePrefix("v")),
                        style = MaterialTheme.typography.titleSmall,
                    )
                    Text(
                        text = stringResource(R.string.update_download),
                        style = MaterialTheme.typography.bodyMedium,
                    )
                }
            }
        }
    }
}

/** Where to reach Nyancat Labs. The address is the one on nyancatlabs.com and in the Play listing. */
internal const val CONTACT_EMAIL = "hej@nyancatlabs.com"

/** Whisper's project on Hosted Weblate, where the translations are fixed and added. */
internal const val WEBLATE_URL = "https://hosted.weblate.org/projects/whisper/"

private data class ContactRow(
    @StringRes val titleId: Int,
    val icon: ImageVector,
    /** Shown under the title as it is (the address), or else [summaryId]. */
    val summary: String? = null,
    @StringRes val summaryId: Int = -1,
    val url: String? = null,
    val route: NavRoute? = null,
)

private val contactRows = listOf(
    ContactRow(
        titleId = R.string.about_contact_email,
        icon = Phosphor.EnvelopeSimple,
        summary = CONTACT_EMAIL,
        url = "mailto:$CONTACT_EMAIL",
    ),
    ContactRow(
        titleId = R.string.about_contact_issues,
        icon = Phosphor.GithubLogo,
        summaryId = R.string.about_contact_issues_summary,
        url = "https://github.com/Nyancat-Labs/whisper_feed/issues",
    ),
    // The release that brought ten languages, all but two not yet read by
    // anyone who speaks them, says where to fix them (Szept 570). The pencil:
    // the icon set has no translate symbol.
    ContactRow(
        titleId = R.string.about_translate,
        icon = Phosphor.PencilSimple,
        summaryId = R.string.about_translate_summary,
        url = WEBLATE_URL,
    ),
    // The same page as Help → Report a problem: a report with the
    // diagnostics attached, by email or saved to Downloads.
    ContactRow(
        titleId = R.string.report_problem,
        icon = Phosphor.Megaphone,
        summaryId = R.string.about_contact_report_summary,
        route = NavRoute.SettingsSection(SettingsSectionName.DIAGNOSTICS),
    ),
)

private data class Link(
    val icon: ImageVector,
    @StringRes val labelResId: Int,
    val url: String
)

private data class TeamMember(
    @StringRes val name: Int,
    @StringRes val descriptionRes: Int,
    /** An address, a drawable, or null for the empty circle. */
    val photo: Any?,
    val webpage: String
)

/**
 * Where this came from.
 *
 * There were four links here and all of them belonged to Neo Feed: its
 * repository under "Source code", and its Telegram and Matrix rooms under
 * "Channel" and "Community". Sending a Whisper reader to another project's
 * chat rooms to ask about this app helps nobody in either place.
 *
 * Whisper's own repository leads the list now that it is renamed and public.
 * It was deliberately left out while `076feed` was still the name, because a
 * link that 404s the week after release is worse than no link.
 */
private val links = listOf(
    Link(
        icon = Phosphor.GithubLogo,
        labelResId = R.string.about_source_code,
        url = "https://github.com/Nyancat-Labs/whisper_feed"
    ),
    // The app had no route to either of these at all: a reader who wanted to
    // know what Whisper does with their reading had to find the repository
    // and go looking. They lead the rest of the row for that reason, and
    // point at the files in the repository rather than a copy on a website,
    // so the text cannot drift from the version the source was checked
    // against.
    Link(
        icon = Phosphor.EyeSlash,
        labelResId = R.string.about_privacy,
        url = "https://github.com/Nyancat-Labs/whisper_feed/blob/main/PRIVACY.md"
    ),
    Link(
        icon = Phosphor.Info,
        labelResId = R.string.about_disclaimer,
        url = "https://github.com/Nyancat-Labs/whisper_feed/blob/main/DISCLAIMER.md"
    ),
    Link(
        icon = Phosphor.Browser,
        labelResId = R.string.about_website,
        url = "https://nyancatlabs.com"
    ),
)

/**
 * Where to chip in, for anyone who wants to.
 *
 * A link out rather than an in-app purchase, and that is a decision rather
 * than a stage on the way to one. Play's billing library is proprietary, and
 * it would be the only proprietary dependency in an app whose whole claim is
 * that it has none — F-Droid would flag it, and the privacy statement would
 * have to grow a paragraph explaining an exception. For a voluntary tip that
 * gates nothing, a link costs the reader one tap and costs the app nothing.
 *
 * It sits at the bottom of About, on its own, once. Nothing in the app is
 * withheld from anyone who ignores it, and nothing changes for anyone who
 * does not — which is the only arrangement that leaves the reader free to
 * decide it is not for them.
 *
 * Ko-fi rather than GitHub Sponsors: it needed no enrolment queue, and it
 * takes nothing from a one-off tip.
 */
private const val SUPPORT_URL = "https://ko-fi.com/nyancatlabs"

/**
 * Whisper's author.
 *
 * Kept separate from the Neo Feed credit below rather than appended to it:
 * one list of three people under one heading would claim a team that does not
 * exist and would take credit for Neo Feed's work at the same time.
 */
private val whisperTeam = listOf(
    TeamMember(
        name = R.string.about_whisper_author,
        descriptionRes = R.string.about_whisper_role,
        // Bundled rather than fetched: the About page asks nothing of the
        // network. From docs/brand/nyancat_labs.
        photo = R.drawable.nyancat_labs_symbol,
        webpage = "https://nyancatlabs.com"
    ),
)

/**
 * Neo Feed and HomeFeeder themselves, under their authors rather than among
 * Whisper's own links at the top (owner, 19 October): the header is for this
 * app, and the projects it grew from are credited where their people are.
 * HomeFeeder keeps its row because it is the root of the line: its SDK
 * package is still named in this app's ProGuard rules, and Lawnchair's feed
 * whitelist still carries its package.
 */
private val projects = listOf(
    TeamMember(
        name = R.string.about_upstream,
        descriptionRes = R.string.about_upstream_role,
        photo = "https://github.com/NeoApplications.png",
        webpage = "https://github.com/NeoApplications/Neo-Feed"
    ),
    TeamMember(
        name = R.string.about_origin,
        descriptionRes = R.string.about_origin_role,
        photo = "https://github.com/iTaysonLab.png",
        webpage = "https://github.com/iTaysonLab/HomeFeeder"
    ),
)

private val contributors = listOf(
    TeamMember(
        name = R.string.about_developer,
        descriptionRes = R.string.author_role,
        photo = "https://avatars.githubusercontent.com/u/6044050",
        webpage = "https://github.com/saulhdev"
    ),
    TeamMember(
        name = R.string.about_developer2,
        descriptionRes = R.string.author_role,
        photo = "https://avatars.githubusercontent.com/u/40302595",
        webpage = "https://github.com/machiav3lli"
    )
)
