// components.jsx — reusable Material 3 components for «AI HOT»
// Depends on window: TYPE, scaleType, DENSITY (from tokens.jsx)
// Exports (to window): Icon, Spinner, Chip, NewsCard, FeaturedCard, TopAppBar,
//   NavigationBar, SkeletonFeed, EmptyState, ErrorState, RefreshSpinner

const { useState: _useState, useRef: _useRef, useEffect: _useEffect } = React;

// ── Material Symbols icon ────────────────────────────────────────────────
function Icon({ name, size = 24, fill = 0, weight = 400, color = 'currentColor', style = {} }) {
  return (
    <span
      className="material-symbols-rounded"
      style={{
        fontSize: size, color, lineHeight: 1, userSelect: 'none',
        fontVariationSettings: `'FILL' ${fill}, 'wght' ${weight}, 'GRAD' 0, 'opsz' ${size}`,
        ...style,
      }}
    >{name}</span>
  );
}

// ── Material 3 circular progress (indeterminate) ─────────────────────────
function Spinner({ size = 40, stroke = 4, color }) {
  return (
    <svg width={size} height={size} viewBox="0 0 48 48"
         style={{ animation: 'aih-rotate 1.4s linear infinite' }}>
      <circle cx="24" cy="24" r="20" fill="none" stroke={color} strokeWidth={stroke}
              strokeLinecap="round" strokeDasharray="90 150"
              style={{ animation: 'aih-dash 1.4s ease-in-out infinite' }} />
    </svg>
  );
}

// ── Section chip ─────────────────────────────────────────────────────────
function Chip({ label, theme, mult = 1, tone = 'neutral' }) {
  const accent = tone === 'accent';
  return (
    <span style={{
      display: 'inline-flex', alignItems: 'center',
      padding: '3px 10px', borderRadius: 8,
      background: accent ? theme.primaryContainer : theme.chipBg,
      color: accent ? theme.onPrimaryContainer : theme.chipText,
      ...scaleType(TYPE.chip, mult),
      letterSpacing: 0.3, whiteSpace: 'nowrap',
    }}>{label}</span>
  );
}

// ── Bookmark icon button ─────────────────────────────────────────────────
function SaveButton({ saved, onClick, theme, size = 22 }) {
  return (
    <button onClick={(e) => { e.stopPropagation(); onClick(); }}
      className="aih-iconbtn"
      aria-label={saved ? '取消收藏' : '收藏'}
      style={{
        width: 40, height: 40, borderRadius: 20, border: 'none', cursor: 'pointer',
        background: 'transparent', display: 'flex', alignItems: 'center',
        justifyContent: 'center', flexShrink: 0, padding: 0,
        color: saved ? theme.primary : theme.onSurfaceMuted,
      }}>
      <Icon name="bookmark" size={size} fill={saved ? 1 : 0} />
    </button>
  );
}

// ── News card (text-only) ────────────────────────────────────────────────
function NewsCard({ article, theme, mult, dens, saved, onToggleSave, onOpen, showChip = true, hit = null }) {
  return (
    <article onClick={() => onOpen(article)}
      className="aih-pressable"
      style={{
        background: theme.surface, borderRadius: 12, padding: dens.cardPad,
        boxShadow: theme.shadow, border: `1px solid ${theme.outline}`,
        display: 'flex', flexDirection: 'column', gap: dens.cardGap,
        cursor: 'pointer', WebkitTapHighlightColor: 'transparent',
      }}>
      {(showChip || hit) && (
        <div style={{ display: 'flex', alignItems: 'center', gap: 8 }}>
          {hit && <HitChip label={hit} theme={theme} mult={mult} />}
          {showChip && <Chip label={article.section} theme={theme} mult={mult} tone="accent" />}
          {article.hot && (
            <span style={{ display: 'inline-flex', alignItems: 'center', gap: 2,
              color: theme.primary, ...scaleType(TYPE.chip, mult) }}>
              <Icon name="local_fire_department" size={14 * mult} fill={1} /> 热
            </span>
          )}
        </div>
      )}
      <h3 style={{
        margin: 0, color: theme.onSurface, ...scaleType(TYPE.cardTitle, mult),
        display: '-webkit-box', WebkitLineClamp: 2, WebkitBoxOrient: 'vertical',
        overflow: 'hidden', textWrap: 'pretty',
      }}>{article.title}</h3>
      <p style={{
        margin: 0, color: theme.onSurfaceBody, ...scaleType(TYPE.body, mult),
        display: '-webkit-box', WebkitLineClamp: dens.bodyLines, WebkitBoxOrient: 'vertical',
        overflow: 'hidden', textWrap: 'pretty',
      }}>{article.summary}</p>
      <div style={{ display: 'flex', alignItems: 'center', gap: 6, marginTop: 2 }}>
        <span style={{ color: theme.onSurfaceMuted, ...scaleType(TYPE.meta, mult) }}>{article.source}</span>
        <span style={{ color: theme.onSurfaceMuted, opacity: 0.6, fontSize: 12 * mult }}>·</span>
        <span style={{ color: theme.onSurfaceMuted, ...scaleType(TYPE.meta, mult) }}>{article.time}</span>
        <div style={{ flex: 1 }} />
        <SaveButton saved={saved} onClick={() => onToggleSave(article.id)} theme={theme} />
      </div>
    </article>
  );
}

// ── Featured hero card ───────────────────────────────────────────────────
function FeaturedCard({ article, theme, mult, dens, saved, onToggleSave, onOpen }) {
  return (
    <article onClick={() => onOpen(article)}
      className="aih-pressable"
      style={{
        background: theme.surfaceHi, borderRadius: 16, padding: dens.cardPad + 4,
        border: `1px solid ${theme.outline}`, boxShadow: theme.shadowHi,
        display: 'flex', flexDirection: 'column', gap: 12, cursor: 'pointer',
        position: 'relative', overflow: 'hidden', WebkitTapHighlightColor: 'transparent',
      }}>
      {/* accent rail */}
      <div style={{ position: 'absolute', left: 0, top: 0, bottom: 0, width: 4, background: theme.primary }} />
      <div style={{ display: 'flex', alignItems: 'center', gap: 8 }}>
        <span style={{ display: 'inline-flex', alignItems: 'center', gap: 4,
          color: theme.primary, ...scaleType(TYPE.chip, mult), letterSpacing: 0.4 }}>
          <Icon name="auto_awesome" size={15 * mult} fill={1} /> 今日头条
        </span>
      </div>
      <h2 style={{
        margin: 0, color: theme.onSurface, fontSize: 22 * mult, fontWeight: 700, lineHeight: 1.3,
        textWrap: 'pretty',
      }}>{article.title}</h2>
      <p style={{
        margin: 0, color: theme.onSurfaceBody, ...scaleType(TYPE.body, mult),
        display: '-webkit-box', WebkitLineClamp: 3, WebkitBoxOrient: 'vertical', overflow: 'hidden',
        textWrap: 'pretty',
      }}>{article.summary}</p>
      <div style={{ display: 'flex', alignItems: 'center', gap: 6 }}>
        <span style={{ color: theme.onSurfaceMuted, ...scaleType(TYPE.meta, mult) }}>{article.source}</span>
        <span style={{ color: theme.onSurfaceMuted, opacity: 0.6, fontSize: 12 * mult }}>·</span>
        <span style={{ color: theme.onSurfaceMuted, ...scaleType(TYPE.meta, mult) }}>{article.read}</span>
        <div style={{ flex: 1 }} />
        <SaveButton saved={saved} onClick={() => onToggleSave(article.id)} theme={theme} />
      </div>
    </article>
  );
}

// ── Top app bar (Large → Medium collapse on scroll) ──────────────────────
function TopAppBar({ title, subtitle, scrollY = 0, theme, mult = 1, actions = [], leading = null, variant = 'large', brand = null }) {
  const p = Math.min(Math.max(scrollY / 56, 0), 1);     // collapse progress
  const largeH = (1 - p) * (48 * mult);

  // Brand variant: fixed small bar, wordmark left + actions right (no collapse)
  if (variant === 'brand' || variant === 'small') {
    const isBrand = variant === 'brand';
    return (
      <div style={{
        background: theme.appBar, position: 'sticky', top: 0, zIndex: 20,
        boxShadow: scrollY > 4 ? theme.shadow : 'none', transition: 'box-shadow .2s ease',
      }}>
        <div style={{ height: 56, display: 'flex', alignItems: 'center', padding: '0 6px 0 16px' }}>
          {isBrand ? (
            <span style={{ display: 'inline-flex', alignItems: 'center', gap: 7 }}>
              <span style={{ width: 26, height: 26, borderRadius: 8, background: theme.primary,
                color: theme.onPrimary, display: 'inline-flex', alignItems: 'center', justifyContent: 'center' }}>
                <Icon name="bolt" size={18} fill={1} color={theme.onPrimary} />
              </span>
              <span style={{ color: theme.onSurface, fontSize: 20 * mult, fontWeight: 700, letterSpacing: 0.5 }}>
                AI HOT
              </span>
            </span>
          ) : (
            <span style={{ color: theme.onSurface, fontSize: 20 * mult, fontWeight: 700 }}>{title}</span>
          )}
          <div style={{ flex: 1 }} />
          {actions.map((act, i) => (
            <button key={i} onClick={act.onClick} className="aih-iconbtn" aria-label={act.label}
              style={{ width: 48, height: 48, borderRadius: 24, border: 'none', background: 'transparent',
                display: 'flex', alignItems: 'center', justifyContent: 'center', cursor: 'pointer',
                color: act.active ? theme.primary : theme.onSurface }}>
              <Icon name={act.icon} size={24} fill={act.active ? 1 : 0} />
            </button>
          ))}
        </div>
      </div>
    );
  }

  return (
    <div style={{
      background: theme.appBar, position: 'sticky', top: 0, zIndex: 20,
      boxShadow: p > 0.5 ? theme.shadow : 'none',
      transition: 'box-shadow .2s ease',
    }}>
      <div style={{ height: 56, display: 'flex', alignItems: 'center', padding: '0 4px' }}>
        {leading && (
          <button onClick={leading.onClick} className="aih-iconbtn" aria-label={leading.label}
            style={{ width: 48, height: 48, borderRadius: 24, border: 'none', background: 'transparent',
              display: 'flex', alignItems: 'center', justifyContent: 'center', cursor: 'pointer', color: theme.onSurface }}>
            <Icon name={leading.icon} size={24} color={theme.onSurface} />
          </button>
        )}
        <span style={{
          flex: 1, padding: leading ? 0 : '0 12px', color: theme.onSurface,
          fontSize: 20 * mult, fontWeight: 600, opacity: p, transform: `translateY(${(1 - p) * 6}px)`,
          transition: 'opacity .15s ease', whiteSpace: 'nowrap', overflow: 'hidden', textOverflow: 'ellipsis',
        }}>{title}</span>
        <div style={{ display: 'flex', alignItems: 'center' }}>
          {actions.map((act, i) => (
            <button key={i} onClick={act.onClick} className="aih-iconbtn" aria-label={act.label}
              style={{ width: 48, height: 48, borderRadius: 24, border: 'none', background: 'transparent',
                display: 'flex', alignItems: 'center', justifyContent: 'center', cursor: 'pointer',
                color: act.active ? theme.primary : theme.onSurface, position: 'relative' }}>
              <Icon name={act.icon} size={24} fill={act.active ? 1 : 0} />
            </button>
          ))}
        </div>
      </div>
      {/* collapsing large title */}
      <div style={{ height: largeH, overflow: 'hidden', opacity: 1 - p, padding: '0 16px',
        display: 'flex', flexDirection: 'column', justifyContent: 'flex-end' }}>
        <div style={{ color: theme.onSurface, fontSize: 28 * mult, fontWeight: 700, lineHeight: 1.15,
          transform: `translateY(${p * -8}px)` }}>{title}</div>
      </div>
      {subtitle && (
        <div style={{ height: (1 - p) * (22 * mult), overflow: 'hidden', opacity: 1 - p, padding: '0 16px' }}>
          <div style={{ color: theme.onSurfaceMuted, fontSize: 13 * mult, paddingTop: 2 }}>{subtitle}</div>
        </div>
      )}
      <div style={{ height: largeH > 0 || subtitle ? 12 * (1 - p) : 0 }} />
    </div>
  );
}

// ── Bottom navigation bar (Material 3) ───────────────────────────────────
function NavigationBar({ items, active, onChange, theme, mult = 1 }) {
  return (
    <nav style={{
      background: theme.navBar, borderTop: `1px solid ${theme.divider}`,
      display: 'flex', padding: '8px 0 10px', flexShrink: 0,
      boxShadow: theme.mode === 'dark' ? 'none' : '0 -1px 0 rgba(0,0,0,0.02)',
    }}>
      {items.map((it) => {
        const on = it.key === active;
        return (
          <button key={it.key} onClick={() => onChange(it.key)}
            className="aih-navitem" aria-label={it.label} aria-selected={on}
            style={{
              flex: 1, border: 'none', background: 'transparent', cursor: 'pointer',
              display: 'flex', flexDirection: 'column', alignItems: 'center', gap: 4, padding: 0,
              WebkitTapHighlightColor: 'transparent',
            }}>
            <div style={{
              width: 64, height: 32, borderRadius: 16, display: 'flex', alignItems: 'center',
              justifyContent: 'center', position: 'relative',
              background: on ? theme.primaryContainer : 'transparent',
              transition: 'background .2s ease',
            }}>
              <Icon name={it.icon} size={24} fill={on ? 1 : 0}
                color={on ? theme.onPrimaryContainer : theme.onSurfaceMuted} />
              {it.badge ? (
                <span style={{ position: 'absolute', top: 2, right: 14, minWidth: 16, height: 16,
                  borderRadius: 8, background: theme.primary, color: theme.onPrimary, fontSize: 10,
                  fontWeight: 700, display: 'flex', alignItems: 'center', justifyContent: 'center',
                  padding: '0 4px', boxSizing: 'border-box' }}>{it.badge}</span>
              ) : null}
            </div>
            <span style={{
              ...scaleType(TYPE.label, mult), color: on ? theme.onSurface : theme.onSurfaceMuted,
              fontWeight: on ? 600 : 500,
            }}>{it.label}</span>
          </button>
        );
      })}
    </nav>
  );
}

// ── Skeleton (shimmer) ───────────────────────────────────────────────────
function SkelBar({ w, h = 12, r = 6, theme }) {
  return <div style={{ width: w, height: h, borderRadius: r, background: theme.skeleton,
    backgroundImage: `linear-gradient(90deg, ${theme.skeleton} 0%, ${theme.skeletonHi} 50%, ${theme.skeleton} 100%)`,
    backgroundSize: '200% 100%', animation: 'aih-shimmer 1.3s ease-in-out infinite' }} />;
}
function SkeletonCard({ theme, dens }) {
  return (
    <div style={{ background: theme.surface, borderRadius: 12, padding: dens.cardPad,
      border: `1px solid ${theme.outline}`, display: 'flex', flexDirection: 'column', gap: dens.cardGap }}>
      <SkelBar w={56} h={20} r={8} theme={theme} />
      <SkelBar w="92%" h={16} theme={theme} />
      <SkelBar w="70%" h={16} theme={theme} />
      <div style={{ height: 2 }} />
      <SkelBar w="100%" h={11} theme={theme} />
      <SkelBar w="100%" h={11} theme={theme} />
      <SkelBar w="40%" h={11} theme={theme} />
      <div style={{ display: 'flex', gap: 8, marginTop: 4, alignItems: 'center' }}>
        <SkelBar w={64} h={10} theme={theme} />
        <SkelBar w={48} h={10} theme={theme} />
      </div>
    </div>
  );
}
function SkeletonFeed({ theme, dens, count = 5 }) {
  return (
    <div style={{ display: 'flex', flexDirection: 'column', gap: dens.listGap, padding: `4px 16px 16px` }}>
      {Array.from({ length: count }).map((_, i) => <SkeletonCard key={i} theme={theme} dens={dens} />)}
    </div>
  );
}

// ── Empty & error states ─────────────────────────────────────────────────
function StateView({ icon, title, desc, action, theme, mult = 1, tone = 'muted' }) {
  return (
    <div style={{ display: 'flex', flexDirection: 'column', alignItems: 'center', justifyContent: 'center',
      textAlign: 'center', padding: '64px 40px', gap: 8, minHeight: 360 }}>
      <div style={{ width: 96, height: 96, borderRadius: 48, display: 'flex', alignItems: 'center',
        justifyContent: 'center', background: tone === 'error' ? (theme.mode === 'dark' ? 'rgba(255,120,120,0.10)' : '#FDECEC') : theme.primaryContainer,
        marginBottom: 8 }}>
        <Icon name={icon} size={44} color={tone === 'error' ? (theme.mode === 'dark' ? '#FF9E9E' : '#D14343') : theme.onPrimaryContainer} fill={0} weight={300} />
      </div>
      <div style={{ color: theme.onSurface, fontSize: 17 * mult, fontWeight: 600 }}>{title}</div>
      <div style={{ color: theme.onSurfaceMuted, ...scaleType(TYPE.body, mult), maxWidth: 260 }}>{desc}</div>
      {action && (
        <button onClick={action.onClick} className="aih-pressable"
          style={{ marginTop: 14, border: 'none', cursor: 'pointer',
            background: theme.primary, color: theme.onPrimary, borderRadius: 100,
            padding: '11px 26px', fontSize: 15 * mult, fontWeight: 600, display: 'inline-flex',
            alignItems: 'center', gap: 8, boxShadow: theme.shadow }}>
          {action.icon && <Icon name={action.icon} size={18} color={theme.onPrimary} />}
          {action.label}
        </button>
      )}
    </div>
  );
}
function EmptyState({ theme, mult, ...rest }) {
  return <StateView theme={theme} mult={mult} icon="bookmark_added" {...rest} />;
}
function ErrorState({ theme, mult, onRetry }) {
  return <StateView theme={theme} mult={mult} tone="error" icon="cloud_off"
    title="加载失败" desc="网络似乎开了点小差，请检查连接后重试。"
    action={{ label: '重试', icon: 'refresh', onClick: onRetry }} />;
}

// ── Pull-to-refresh spinner ──────────────────────────────────────────────
function RefreshSpinner({ theme, progress = 1, spinning = false }) {
  return (
    <div style={{ display: 'flex', alignItems: 'center', justifyContent: 'center',
      height: spinning || progress > 0 ? 52 : 0, overflow: 'hidden', transition: 'height .2s ease' }}>
      <div style={{ width: 40, height: 40, borderRadius: 20, background: theme.surface,
        boxShadow: theme.shadowHi, display: 'flex', alignItems: 'center', justifyContent: 'center',
        opacity: Math.min(progress, 1) }}>
        {spinning
          ? <Spinner size={26} stroke={3.5} color={theme.primary} />
          : <Icon name="arrow_downward" size={22} color={theme.primary}
              style={{ transform: `rotate(${progress * 180}deg)`, transition: 'transform .1s' }} />}
      </div>
    </div>
  );
}

// ── Daily-digest section card (header + 2–3 news rows) ───────────────────
function DigestRow({ article, theme, mult, saved, onToggleSave, onOpen, last }) {
  return (
    <div onClick={() => onOpen(article)} className="aih-pressable"
      style={{ display: 'flex', gap: 12, padding: '12px 0', cursor: 'pointer',
        borderBottom: last ? 'none' : `1px solid ${theme.divider}`, WebkitTapHighlightColor: 'transparent' }}>
      <div style={{ flex: 1, minWidth: 0, display: 'flex', flexDirection: 'column', gap: 4 }}>
        <div style={{ display: 'flex', alignItems: 'baseline', gap: 6 }}>
          <h4 style={{ margin: 0, flex: 1, color: theme.onSurface, ...scaleType(TYPE.cardTitle, mult),
            display: '-webkit-box', WebkitLineClamp: 2, WebkitBoxOrient: 'vertical', overflow: 'hidden',
            textWrap: 'pretty' }}>{article.title}</h4>
          {article.hot && <Icon name="local_fire_department" size={15 * mult} fill={1} color={theme.primary} />}
        </div>
        <p style={{ margin: 0, color: theme.onSurfaceBody, ...scaleType(TYPE.body, mult),
          display: '-webkit-box', WebkitLineClamp: 1, WebkitBoxOrient: 'vertical', overflow: 'hidden' }}>
          {article.summary}</p>
        <span style={{ color: theme.onSurfaceMuted, ...scaleType(TYPE.meta, mult) }}>
          {article.source} · {article.time}</span>
      </div>
      <SaveButton saved={saved} onClick={() => onToggleSave(article.id)} theme={theme} size={20} />
    </div>
  );
}
function DigestSectionCard({ section, items, theme, mult, dens, saved, onToggleSave, onOpen, onViewAll }) {
  return (
    <section style={{ background: theme.surface, borderRadius: 12, padding: `${dens.cardPad}px ${dens.cardPad}px 4px`,
      border: `1px solid ${theme.outline}`, boxShadow: theme.shadow }}>
      <div style={{ display: 'flex', alignItems: 'center', gap: 8, paddingBottom: 4 }}>
        <span style={{ fontSize: 18 * mult, lineHeight: 1 }}>{section.emoji}</span>
        <span style={{ flex: 1, color: theme.onSurface, fontSize: 16 * mult, fontWeight: 700 }}>{section.name}</span>
        <button onClick={onViewAll} className="aih-iconbtn"
          style={{ border: 'none', background: 'transparent', color: theme.primary, cursor: 'pointer',
            fontSize: 13 * mult, fontWeight: 600, padding: '6px 8px', borderRadius: 8,
            display: 'inline-flex', alignItems: 'center', gap: 2 }}>
          查看全部 <Icon name="chevron_right" size={16 * mult} color={theme.primary} />
        </button>
      </div>
      <div>
        {items.map((a, i) => (
          <DigestRow key={a.id} article={a} theme={theme} mult={mult}
            saved={saved.has(a.id)} onToggleSave={onToggleSave} onOpen={onOpen} last={i === items.length - 1} />
        ))}
      </div>
    </section>
  );
}

// ── Amber fallback banner (today's digest not yet generated) ─────────────
function FallbackBanner({ theme, mult }) {
  const dark = theme.mode === 'dark';
  return (
    <div style={{ margin: '0 16px', display: 'flex', alignItems: 'flex-start', gap: 10,
      background: dark ? 'rgba(245,180,60,0.12)' : '#FFF6E0',
      border: `1px solid ${dark ? 'rgba(245,180,60,0.35)' : '#F6DFA0'}`,
      borderRadius: 12, padding: '12px 14px' }}>
      <Icon name="schedule" size={20 * mult} color={dark ? '#F2C04E' : '#B07A12'} fill={1} />
      <span style={{ flex: 1, color: dark ? '#E9CE8C' : '#8A6410', ...scaleType(TYPE.body, mult), lineHeight: 1.45 }}>
        今日日报尚未生成（通常 08:00 后更新），当前展示昨日日报。
      </span>
    </div>
  );
}

// ── Digest skeleton (section-card shaped, ~180dp tall) ───────────────────
function SkeletonDigestCard({ theme }) {
  return (
    <div style={{ background: theme.surface, borderRadius: 12, padding: 16, border: `1px solid ${theme.outline}`,
      display: 'flex', flexDirection: 'column', gap: 14, minHeight: 180 }}>
      <div style={{ display: 'flex', alignItems: 'center', gap: 8 }}>
        <SkelBar w={24} h={24} r={6} theme={theme} />
        <SkelBar w={96} h={16} theme={theme} />
        <div style={{ flex: 1 }} />
        <SkelBar w={56} h={12} theme={theme} />
      </div>
      {[0, 1].map((i) => (
        <div key={i} style={{ display: 'flex', flexDirection: 'column', gap: 7,
          paddingBottom: 12, borderBottom: i === 0 ? `1px solid ${theme.divider}` : 'none' }}>
          <SkelBar w="88%" h={15} theme={theme} />
          <SkelBar w="100%" h={11} theme={theme} />
          <SkelBar w={120} h={10} theme={theme} />
        </div>
      ))}
    </div>
  );
}
function SkeletonDigest({ theme, count = 5 }) {
  return (
    <div style={{ display: 'flex', flexDirection: 'column', gap: 12, padding: '4px 16px 24px' }}>
      {Array.from({ length: count }).map((_, i) => <SkeletonDigestCard key={i} theme={theme} />)}
    </div>
  );
}

// ── Search field (browse, tappable) ─────────────────────────────────────
function SearchField({ theme, mult, placeholder = '搜索标题 / 摘要', onTap }) {
  return (
    <button onClick={onTap} className="aih-pressable"
      style={{ display: 'flex', alignItems: 'center', gap: 10, width: '100%', cursor: 'text',
        background: theme.mode === 'dark' ? 'rgba(255,255,255,0.06)' : '#F0F0F0',
        border: 'none', borderRadius: 28, padding: '0 16px', height: 48, textAlign: 'left' }}>
      <Icon name="search" size={22} color={theme.onSurfaceMuted} />
      <span style={{ flex: 1, color: theme.onSurfaceMuted, fontSize: 15 * mult }}>{placeholder}</span>
    </button>
  );
}

// ── Search app bar (active input) ────────────────────────────────────────
function SearchAppBar({ theme, mult, value, onChange, onBack, onClear, inputRef }) {
  return (
    <div style={{ background: theme.appBar, position: 'sticky', top: 0, zIndex: 20,
      padding: '8px 12px 8px 4px', boxShadow: theme.shadow }}>
      <div style={{ display: 'flex', alignItems: 'center', gap: 4,
        background: theme.mode === 'dark' ? 'rgba(255,255,255,0.06)' : '#F0F0F0',
        borderRadius: 28, paddingRight: 8 }}>
        <button onClick={onBack} className="aih-iconbtn" aria-label="返回"
          style={{ width: 44, height: 44, borderRadius: 22, border: 'none', background: 'transparent',
            display: 'flex', alignItems: 'center', justifyContent: 'center', cursor: 'pointer', color: theme.onSurface }}>
          <Icon name="arrow_back" size={22} color={theme.onSurface} />
        </button>
        <input ref={inputRef} value={value} onChange={(e) => onChange(e.target.value)}
          placeholder="搜索标题 / 摘要" autoFocus
          style={{ flex: 1, border: 'none', outline: 'none', background: 'transparent',
            fontSize: 16 * mult, color: theme.onSurface, fontFamily: 'inherit', minWidth: 0 }} />
        {value && (
          <button onClick={onClear} className="aih-iconbtn" aria-label="清空"
            style={{ width: 36, height: 36, borderRadius: 18, border: 'none', background: 'transparent',
              display: 'flex', alignItems: 'center', justifyContent: 'center', cursor: 'pointer', color: theme.onSurfaceMuted }}>
            <Icon name="close" size={20} color={theme.onSurfaceMuted} />
          </button>
        )}
      </div>
    </div>
  );
}

// ── Filter chip ──────────────────────────────────────────────────────────
function FilterChip({ label, selected, onClick, theme, mult }) {
  return (
    <button onClick={onClick} className="aih-pressable"
      style={{ display: 'inline-flex', alignItems: 'center', gap: 5, whiteSpace: 'nowrap',
        height: 34, padding: selected ? '0 14px 0 10px' : '0 14px', borderRadius: 10, cursor: 'pointer',
        background: selected ? theme.primaryContainer : 'transparent',
        border: selected ? `1px solid ${theme.primaryContainer}` : `1px solid ${theme.outline}`,
        color: selected ? theme.onPrimaryContainer : theme.onSurfaceMuted,
        fontSize: 13.5 * mult, fontWeight: selected ? 600 : 500, transition: 'background .15s' }}>
      {selected && <Icon name="check" size={16 * mult} color={theme.onPrimaryContainer} />}
      {label}
    </button>
  );
}
function ChipRow({ children, pad = 16 }) {
  return (
    <div style={{ display: 'flex', gap: 8, overflowX: 'auto', padding: `0 ${pad}px`,
      scrollbarWidth: 'none', WebkitOverflowScrolling: 'touch' }}
      className="aih-noscroll">{children}</div>
  );
}

// ── Bottom "load more" indicator ─────────────────────────────────────────
function LoadMore({ theme, mult, done }) {
  if (done) return (
    <div style={{ textAlign: 'center', color: theme.onSurfaceMuted, fontSize: 12 * mult, padding: '16px 0 8px' }}>
      · 已到底部 ·
    </div>
  );
  return (
    <div style={{ display: 'flex', alignItems: 'center', justifyContent: 'center', gap: 10, padding: '16px 0' }}>
      <Spinner size={22} stroke={3} color={theme.primary} />
      <span style={{ color: theme.onSurfaceMuted, fontSize: 13 * mult }}>加载中…</span>
    </div>
  );
}

// ── Matched-keyword chip (filled tonal) ──────────────────────────────────
function HitChip({ label, theme, mult }) {
  return (
    <span style={{ display: 'inline-flex', alignItems: 'center', gap: 3,
      background: theme.primaryContainer, color: theme.onPrimaryContainer,
      borderRadius: 8, padding: '3px 9px 3px 6px', fontSize: 12 * mult, fontWeight: 600, whiteSpace: 'nowrap' }}>
      <Icon name="sell" size={13 * mult} fill={1} color={theme.onPrimaryContainer} />{label}
    </span>
  );
}

// ── Input chip (deletable, for subscription keywords) ────────────────────
function InputChip({ label, onDelete, theme, mult }) {
  return (
    <span style={{ display: 'inline-flex', alignItems: 'center', gap: 4, whiteSpace: 'nowrap',
      background: theme.chipBg, color: theme.onSurface, borderRadius: 100, padding: '6px 4px 6px 14px',
      fontSize: 13.5 * mult, border: `1px solid ${theme.outline}` }}>
      {label}
      <button onClick={onDelete} className="aih-iconbtn" aria-label={`删除 ${label}`}
        style={{ width: 24, height: 24, borderRadius: 12, border: 'none', background: 'transparent',
          display: 'flex', alignItems: 'center', justifyContent: 'center', cursor: 'pointer', color: theme.onSurfaceMuted }}>
        <Icon name="close" size={16} color={theme.onSurfaceMuted} />
      </button>
    </span>
  );
}

// ── Bottom sheet (scrim + slide-up panel) ────────────────────────────────
function BottomSheet({ open, onClose, theme, children }) {
  if (!open) return null;
  return (
    <div style={{ position: 'absolute', inset: 0, zIndex: 60, display: 'flex', flexDirection: 'column',
      justifyContent: 'flex-end' }}>
      <div onClick={onClose} style={{ position: 'absolute', inset: 0, background: theme.scrim,
        animation: 'aih-fade .2s ease both' }} />
      <div style={{ position: 'relative', background: theme.surface, borderRadius: '28px 28px 0 0',
        padding: '12px 20px 24px', boxShadow: '0 -8px 30px rgba(0,0,0,0.25)',
        animation: 'aih-sheetup .28s cubic-bezier(.2,.8,.2,1) both' }}>
        <div style={{ width: 36, height: 4, borderRadius: 2, background: theme.onSurfaceMuted, opacity: 0.4,
          margin: '0 auto 14px' }} />
        {children}
      </div>
    </div>
  );
}

// ── Settings list (grouped) ──────────────────────────────────────────────
function SettingsGroup({ title, theme, mult, children }) {
  return (
    <div style={{ marginTop: 12 }}>
      <div style={{ color: theme.onSurfaceMuted, fontSize: 12 * mult, fontWeight: 700, letterSpacing: 0.6,
        padding: '0 18px 8px' }}>{title}</div>
      <div style={{ margin: '0 16px', background: theme.surface, border: `1px solid ${theme.outline}`,
        borderRadius: 12, overflow: 'hidden', boxShadow: theme.shadow }}>{children}</div>
    </div>
  );
}
function SettingsRow({ icon, iconColor, title, subtitle, right, onClick, theme, mult, last, children }) {
  return (
    <div>
      <button onClick={onClick} className={onClick ? 'aih-pressable' : ''}
        style={{ display: 'flex', alignItems: 'center', gap: 16, width: '100%', minHeight: 56,
          padding: '10px 16px', border: 'none', background: 'transparent', textAlign: 'left',
          cursor: onClick ? 'pointer' : 'default',
          borderBottom: last ? 'none' : `1px solid ${theme.divider}` }}>
        {icon && <Icon name={icon} size={24} color={iconColor || theme.onSurfaceMuted} />}
        <div style={{ flex: 1, minWidth: 0 }}>
          <div style={{ color: theme.onSurface, fontSize: 16 * mult, lineHeight: 1.3 }}>{title}</div>
          {subtitle && <div style={{ color: theme.onSurfaceMuted, fontSize: 12 * mult, marginTop: 2 }}>{subtitle}</div>}
        </div>
        {right && <span style={{ color: theme.onSurfaceMuted, fontSize: 13 * mult, display: 'inline-flex',
          alignItems: 'center', gap: 4 }}>{right}</span>}
      </button>
      {children}
    </div>
  );
}

// ── Segmented buttons (Material 3) ───────────────────────────────────────
function SegmentedButtons({ options, value, onChange, theme, mult }) {
  return (
    <div style={{ display: 'flex', border: `1px solid ${theme.outline}`, borderRadius: 100, overflow: 'hidden' }}>
      {options.map((o, i) => {
        const on = o.value === value;
        return (
          <button key={o.value} onClick={() => onChange(o.value)} className="aih-pressable"
            style={{ flex: 1, height: 38, border: 'none', cursor: 'pointer',
              borderLeft: i === 0 ? 'none' : `1px solid ${theme.outline}`,
              background: on ? theme.primaryContainer : 'transparent',
              color: on ? theme.onPrimaryContainer : theme.onSurfaceBody,
              fontSize: 13 * mult, fontWeight: on ? 600 : 500,
              display: 'inline-flex', alignItems: 'center', justifyContent: 'center', gap: 4 }}>
            {on && <Icon name="check" size={15 * mult} color={theme.onPrimaryContainer} />}
            {o.label}
          </button>
        );
      })}
    </div>
  );
}

// ── Alert dialog (Material 3) ────────────────────────────────────────────
function AlertDialog({ open, title, body, cancelLabel = '取消', confirmLabel = '确认', onCancel, onConfirm, theme, mult }) {
  if (!open) return null;
  return (
    <div style={{ position: 'absolute', inset: 0, zIndex: 70, display: 'flex', alignItems: 'center',
      justifyContent: 'center', padding: 28 }}>
      <div onClick={onCancel} style={{ position: 'absolute', inset: 0, background: theme.scrim,
        animation: 'aih-fade .18s ease both' }} />
      <div style={{ position: 'relative', width: '100%', maxWidth: 320, background: theme.surfaceHi,
        borderRadius: 28, padding: '24px', boxShadow: theme.shadowHi,
        animation: 'aih-dialogin .22s cubic-bezier(.2,.8,.2,1) both' }}>
        <div style={{ color: theme.onSurface, fontSize: 20 * mult, fontWeight: 600, marginBottom: 12 }}>{title}</div>
        <div style={{ color: theme.onSurfaceBody, fontSize: 14 * mult, lineHeight: 1.55, marginBottom: 22 }}>{body}</div>
        <div style={{ display: 'flex', justifyContent: 'flex-end', gap: 8 }}>
          <button onClick={onCancel} className="aih-iconbtn"
            style={{ border: 'none', background: 'transparent', color: theme.onSurfaceBody, cursor: 'pointer',
              fontSize: 14 * mult, fontWeight: 600, padding: '10px 14px', borderRadius: 100 }}>{cancelLabel}</button>
          <button onClick={onConfirm} className="aih-iconbtn"
            style={{ border: 'none', background: 'transparent', color: theme.primary, cursor: 'pointer',
              fontSize: 14 * mult, fontWeight: 600, padding: '10px 14px', borderRadius: 100 }}>{confirmLabel}</button>
        </div>
      </div>
    </div>
  );
}

Object.assign(window, {
  Icon, Spinner, Chip, SaveButton, NewsCard, FeaturedCard, TopAppBar, NavigationBar,
  SkeletonFeed, EmptyState, ErrorState, StateView, RefreshSpinner,
  DigestSectionCard, FallbackBanner, SkeletonDigest,
  SearchField, SearchAppBar, FilterChip, ChipRow, LoadMore,
  HitChip, InputChip, BottomSheet,
  SettingsGroup, SettingsRow, SegmentedButtons, AlertDialog,
});
