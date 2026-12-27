package com.habitat.companion.v4.core.design.components

import com.habitat.companion.v4.core.domain.calendar.CalendarEventInstance
import com.habitat.companion.v4.core.domain.friction.FrictionRuleRegistry
import com.habitat.companion.v4.core.domain.module.HabitatModuleManifest
import com.habitat.companion.v4.core.domain.proof.ProofRecord
import com.habitat.companion.v4.core.domain.search.HabitatSearchItem
import com.habitat.companion.v4.core.domain.search.SearchResultKind
import com.habitat.companion.v4.core.domain.settings.SettingSpecRegistry
import com.habitat.companion.v4.core.domain.tags.HabitatTagPresets
import com.habitat.companion.v4.core.domain.tasks.TaskItem

/** Builds the unified Global Search index across actions, tabs, rules, 24 tags, tasks, events & proofs. */
internal fun buildHabitatSearchIndex(
    tasks: List<TaskItem>,
    events: List<CalendarEventInstance>,
    proofs: List<ProofRecord>,
    extraTags: List<Pair<String, String>> = emptyList(),
): List<HabitatSearchItem> = buildList {
    add(HabitatSearchItem("act_focus", SearchResultKind.ACTION, "Start Focus Dial", "180° dial lock-in with Curbox Option C", listOf("lock", "timer", "pomodoro"), routeHint = "focus_dial"))
    add(HabitatSearchItem("act_proof", SearchResultKind.ACTION, "Snap Proof", "Bottom CameraX drawer with live AI check", listOf("photo", "camera", "gemini"), routeHint = "proof_floating"))
    add(HabitatSearchItem("act_wizard", SearchResultKind.ACTION, "Setup Wizard", "Guided permissions & integration link", listOf("onboard", "permissions"), routeHint = "setup_wizard"))
    add(HabitatSearchItem("act_proof_log", SearchResultKind.ACTION, "Open Proof Log", "Full verification history in Settings", listOf("vault", "history", "log"), routeHint = "settings_proof_log"))
    add(HabitatSearchItem("tab_home", SearchResultKind.NAVIGATE, "Home", "Bum Time Bank, focus status & Frog task", listOf("bank", "today"), routeHint = "home"))
    add(HabitatSearchItem("tab_tasks", SearchResultKind.NAVIGATE, "Tasks", "Overdue, Today, Upcoming & Tasks.org", listOf("todo", "dump"), routeHint = "tasks"))
    add(HabitatSearchItem("tab_calendar", SearchResultKind.NAVIGATE, "Calendar", "Agenda, Day, Week, Month & device sync", listOf("events", "schedule", "exams", "labs"), routeHint = "calendar"))
    add(HabitatSearchItem("tab_settings", SearchResultKind.NAVIGATE, "Settings", "Customization Studio, Integrations & Proof Log", listOf("theme", "studio", "gear"), routeHint = "settings"))

    SettingSpecRegistry.all.forEach { spec ->
        add(HabitatSearchItem("set_${spec.key}", SearchResultKind.SETTING, spec.title, "${spec.section.label} · ${spec.summary}", spec.searchKeywords + spec.section.label, isGuarded = spec.frictionRuleId != null, routeHint = "settings"))
    }
    FrictionRuleRegistry.allRules.forEach { rule ->
        add(HabitatSearchItem("rule_${rule.id}", SearchResultKind.FRICTION_RULE, rule.title, "${rule.countdownSeconds}s guard · ${rule.rationale}", listOf("friction", "guard", "30s", rule.id), isGuarded = true, routeHint = "settings"))
    }
    HabitatModuleManifest.entries.forEach { mod ->
        add(HabitatSearchItem("mod_${mod.id}", SearchResultKind.MODULE, mod.title, "${mod.availability.badge} · ${mod.subtitle}", listOf(mod.availability.badge, mod.id), needsSetup = mod.availability.badge == "LIVE", routeHint = "settings_integrations"))
    }
    HabitatTagPresets.all.forEach { preset ->
        add(HabitatSearchItem("preset_tag_${preset.id}", SearchResultKind.SETTING, "#${preset.label}", "${preset.group.label} · Routes to ${preset.calendarHint}", preset.keywords + listOf("tag", preset.id, preset.label), routeHint = "tasks"))
    }
    extraTags.forEach { (id, label) ->
        add(HabitatSearchItem("tag_$id", SearchResultKind.SETTING, "#$label", "Tag preset — routes tasks & calendar", listOf("tag", id, label), routeHint = "tasks"))
    }
    tasks.take(60).forEach { task ->
        add(HabitatSearchItem("task_${task.id}", SearchResultKind.TASK, task.title, "${task.sourceList} · ${task.category}", task.tags + listOf(task.sourceList, task.category), isGuarded = task.aiProofRequired, routeHint = "tasks"))
    }
    events.take(40).forEach { ev ->
        add(HabitatSearchItem("ev_${ev.instanceKey}", SearchResultKind.EVENT, ev.title, ev.calendarName.ifBlank { "Calendar event" }, listOf(ev.calendarName, ev.location), routeHint = "calendar"))
    }
    proofs.take(30).forEach { proof ->
        add(HabitatSearchItem("proof_${proof.id}", SearchResultKind.PROOF, proof.taskTitle.ifBlank { "Quick Proof" }, "${proof.status.label} · +${proof.awardedMinutes}m", listOf(proof.category, proof.status.label), routeHint = "settings_proof_log"))
    }
}
