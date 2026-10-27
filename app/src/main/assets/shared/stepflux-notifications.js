/**
 * StepFlux Shared Notification Module
 * Centralised notification helpers used by all pages (dashboard, profile,
 * activity-history, wallet-rewards) so that identical logic is defined once.
 *
 * Usage (inside each page's <script>):
 *   <script src="../shared/stepflux-notifications.js"></script>
 *   Then call:  window.sfxNotif.init(pageConfig);
 */
(function () {
    'use strict';

    /* ───── Utility: human-readable time elapsed ───── */
    function formatNotifTime(ts) {
        if (!ts) return 'Recently';
        var diffMin = Math.floor((Date.now() - ts) / 60000);
        if (diffMin < 1) return 'Just now';
        if (diffMin < 60) return diffMin + 'm ago';
        var diffHrs = Math.floor(diffMin / 60);
        if (diffHrs < 24) return diffHrs + 'h ago';
        return 'Yesterday';
    }

    /* ───── Clear all notifications & persist flag ───── */
    function clearAllNotifications() {
        localStorage.setItem('stepflux_notifications_cleared', 'true');
        loadNotifications();
        if (window.StepFlux && typeof StepFlux.showToast === 'function') {
            StepFlux.showToast('All notifications cleared 👍');
        }
    }

    /* ───── Build the common notification feed items ───── */
    function buildNotificationFeed(cfg) {
        if (localStorage.getItem('stepflux_notifications_cleared') === 'true') {
            return [];
        }

        var feed = [];

        // 1. Walk session card
        try {
            var walks = window.allWalks;
            if (!walks || walks.length === 0) {
                var stored = localStorage.getItem('stepflux_walk_sessions');
                if (stored) walks = JSON.parse(stored);
            }
            if (Array.isArray(walks) && walks.length > 0) {
                var w = walks[0];
                var km   = Number.parseFloat(w.distance || 0).toFixed(1);
                var stp  = Number.parseInt(w.steps || 0).toLocaleString();
                var sfx  = Number.parseFloat(w.earnings || (w.steps * 0.002)).toFixed(1);
                feed.push({
                    title: cfg.walkTitle   || '\uD83D\uDEB6\u200D\u2642\uFE0F Walk Session Recorded!',
                    desc:  cfg.walkDescFn  ? cfg.walkDescFn(stp, km, sfx)
                                           : 'You logged ' + stp + ' steps (' + km + ' km) and earned +' + sfx + ' SFX coins.',
                    time:  formatNotifTime(w.timestamp || (Date.now() - 3600000)),
                    icon:  'directions_walk',
                    color: cfg.walkColor || 'text-primary-fixed'
                });
            }
        } catch (_) {}

        // 2. Page-specific middle cards (e.g. daily-goal for dashboard)
        if (typeof cfg.middleCards === 'function') {
            var extras = cfg.middleCards();
            if (Array.isArray(extras)) {
                for (var i = 0; i < extras.length; i++) feed.push(extras[i]);
            }
        }

        // 3. SFX balance
        try {
            var bal = Number.parseFloat(localStorage.getItem('stepflux_sfx_balance') || '42.5');
            feed.push({
                title: cfg.balanceTitle || '\uD83D\uDCB0 SFX Wallet Balance Active',
                desc:  cfg.balanceDescFn ? cfg.balanceDescFn(bal)
                                         : 'You have ' + bal.toFixed(1) + ' SFX available. Redeem discount gift cards in Rewards!',
                time:  'Today',
                icon:  'monetization_on',
                color: cfg.balanceColor || 'text-primary-fixed'
            });
        } catch (_) {}

        // 4. Streak
        try {
            var streak = Number.parseInt(localStorage.getItem('stepflux_streak_days') || '5');
            feed.push({
                title: '\uD83D\uDD25 ' + streak + ' Day Streak Active!',
                desc:  cfg.streakDesc || 'Keep walking daily to level up your runner badge.',
                time:  'Active today',
                icon:  'local_fire_department',
                color: cfg.streakColor || 'text-tertiary-fixed-dim'
            });
        } catch (_) {}

        // 5. Welcome
        feed.push({
            title: cfg.welcomeTitle || '\uD83C\uDF89 Welcome to StepFlux!',
            desc:  cfg.welcomeDesc  || 'Walk outdoors with GPS, count steps, and cash out premium coupons & vouchers.',
            time:  'StepFlux',
            icon:  'verified',
            color: cfg.welcomeColor || 'text-primary-fixed'
        });

        return feed;
    }

    /* ───── Render notifications into #notifications-list-container ───── */
    var _renderTemplate = null; // set by init()

    function loadNotifications() {
        var container = document.getElementById('notifications-list-container');
        if (!container) return;

        var notifications = (typeof window._sfxGetRealNotifications === 'function')
            ? window._sfxGetRealNotifications()
            : buildNotificationFeed(window._sfxPageCfg || {});

        if (notifications.length === 0) {
            container.innerHTML = (_renderTemplate && _renderTemplate.empty)
                ? _renderTemplate.empty()
                : '<div class="text-center py-12 px-4">'
                + '<span class="material-symbols-outlined text-4xl text-primary-fixed mb-2 block">notifications_off</span>'
                + '<p class="text-xs font-bold text-on-surface">All caught up!</p>'
                + '<p class="text-[11px] text-on-surface-variant mt-1 leading-snug">No new notifications. Keep walking to earn rewards and receive activity updates.</p>'
                + '<button onclick="localStorage.removeItem(\'stepflux_notifications_cleared\'); loadNotifications();" class="mt-4 px-3 py-1.5 bg-surface-container-high border border-white/10 rounded-lg text-[10px] text-primary-fixed font-bold hover:bg-surface-bright">Reset Alerts</button>'
                + '</div>';
            return;
        }

        if (_renderTemplate && _renderTemplate.item) {
            container.innerHTML = notifications.map(_renderTemplate.item).join('');
        } else {
            container.innerHTML = notifications.map(function (n) {
                return '<div class="bg-surface-container-high border border-white/5 p-3 rounded-xl flex gap-3">'
                    + '<div class="w-8 h-8 rounded-full bg-surface-bright flex items-center justify-center shrink-0 ' + n.color + '">'
                    + '<span class="material-symbols-outlined text-lg">' + n.icon + '</span>'
                    + '</div>'
                    + '<div class="flex-grow">'
                    + '<p class="text-xs font-label-bold text-on-surface leading-tight">' + n.title + '</p>'
                    + '<p class="text-[10px] text-on-surface-variant mt-1 leading-snug">' + n.desc + '</p>'
                    + '<p class="text-[9px] text-on-surface-variant/40 mt-1 uppercase font-bold">' + n.time + '</p>'
                    + '</div></div>';
            }).join('');
        }
    }

    /* ───── Initialise for a specific page ───── */
    function init(pageConfig, renderOverrides) {
        window._sfxPageCfg = pageConfig || {};
        if (renderOverrides) _renderTemplate = renderOverrides;
    }

    /* ───── Public API ───── */
    window.sfxNotif = {
        init: init,
        formatNotifTime: formatNotifTime,
        clearAllNotifications: clearAllNotifications,
        loadNotifications: loadNotifications,
        buildNotificationFeed: buildNotificationFeed
    };

    // Also expose globally so existing onclick handlers keep working
    window.formatNotifTime = formatNotifTime;
    window.clearAllNotifications = clearAllNotifications;
    window.loadNotifications = loadNotifications;
})();
