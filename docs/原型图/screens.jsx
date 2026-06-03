// screens.jsx — screens for «AI HOT»
// Depends on window: TYPE, scaleType, components (NewsCard, FeaturedCard, TopAppBar, etc.)
// Exports (to window): DailyFeed, Featured, Following, Profile, ArticleDetail

const { useState: useS, useRef: useR, useEffect: useE } = React;

// Scrollable body that drives the collapsing app bar + pull-to-refresh
function ScrollBody({ theme, onScroll, onRefresh, children, scrollRef }) {
  const startY = useR(0); const pulling = useR(false);
  const [pull, setPull] = useS(0); const [refreshing, setRefreshing] = useS(false);

  const begin = (y) => { if (scrollRef.current && scrollRef.current.scrollTop <= 0) { startY.current = y; pulling.current = true; } };
  const move = (y) => {
    if (!pulling.current || refreshing) return;
    const d = y - startY.current;
    if (d > 0 && scrollRef.current.scrollTop <= 0) { setPull(Math.min(d * 0.5, 90)); }
  };
  const end = () => {
    if (!pulling.current) return; pulling.current = false;
    if (pull > 56 && onRefresh) {
      setRefreshing(true); setPull(56);
      onRefresh(() => { setRefreshing(false); setPull(0); });
    } else { setPull(0); }
  };

  return (
    <div ref={scrollRef} onScroll={(e) => onScroll(e.target.scrollTop, e.target)}
      onTouchStart={(e) => begin(e.touches[0].clientY)}
      onTouchMove={(e) => move(e.touches[0].clientY)}
      onTouchEnd={end}
      onMouseDown={(e) => begin(e.clientY)}
      onMouseMove={(e) => e.buttons === 1 && move(e.clientY)}
      onMouseUp={end} onMouseLeave={end}
      style={{ flex: 1, overflowY: 'auto', overflowX: 'hidden', position: 'relative',
        background: theme.bg, WebkitOverflowScrolling: 'touch' }}>
      <div style={{ height: refreshing ? 52 : pull, overflow: 'hidden', transition: pulling.current ? 'none' : 'height .25s ease',
        display: 'flex', alignItems: 'flex-end', justifyContent: 'center' }}>
        <RefreshSpinner theme={theme} progress={refreshing ? 1 : pull / 56} spinning={refreshing} />
      </div>
      {children}
    </div>
  );
}

// ── 日报 Feed (版块化日报摘要) ──────────────────────────────────────────────
function DailyFeed({ theme, mult, dens, sections, byId, saved, onToggleSave, onOpen, feedState, onRetry, onRefresh, onGoFeed, onOpenCalendar }) {
  const [scrollY, setScrollY] = useS(0);
  const scrollRef = useR(null);
  const fallback = feedState === 'fallback';
  const dateLabel = fallback ? '2026年6月1日 · 昨日AI日报' : '2026年6月2日 · 今日AI日报';

  let content;
  if (feedState === 'loading') content = <SkeletonDigest theme={theme} count={5} />;
  else if (feedState === 'error') content = <ErrorState theme={theme} mult={mult} onRetry={onRetry} />;
  else if (feedState === 'empty') content = (
    <EmptyState theme={theme} mult={mult} icon="inbox"
      title="今天还没有新资讯" desc="新的 AI 热点会在这里第一时间出现，下拉即可刷新。"
      action={{ label: '刷新', icon: 'refresh', onClick: onRetry }} />
  );
  else content = (
    <div style={{ display: 'flex', flexDirection: 'column', gap: 12, padding: '0 0 24px' }}>
      {fallback && <FallbackBanner theme={theme} mult={mult} />}
      <div style={{ color: theme.onSurfaceMuted, ...scaleType(TYPE.body, mult), padding: '8px 18px 2px' }}>
        {dateLabel}
      </div>
      <div style={{ display: 'flex', flexDirection: 'column', gap: 12, padding: '0 16px' }}>
        {sections.map((sec) => (
          <DigestSectionCard key={sec.key} section={sec}
            items={sec.ids.map((id) => byId[id]).filter(Boolean)}
            theme={theme} mult={mult} dens={dens} saved={saved}
            onToggleSave={onToggleSave} onOpen={onOpen} onViewAll={onGoFeed} />
        ))}
      </div>
      <div style={{ textAlign: 'center', color: theme.onSurfaceMuted, fontSize: 12 * mult, padding: '8px 0 0' }}>
        — 以上为今日日报全部版块 —
      </div>
    </div>
  );

  return (
    <div style={{ display: 'flex', flexDirection: 'column', height: '100%' }}>
      <TopAppBar variant="brand" brand="AI HOT" scrollY={scrollY} theme={theme} mult={mult}
        actions={[{ icon: 'calendar_month', label: '日报存档', onClick: onOpenCalendar }]} />
      <ScrollBody theme={theme} scrollRef={scrollRef} onScroll={setScrollY} onRefresh={onRefresh}>
        {content}
      </ScrollBody>
    </div>
  );
}

// ── 精选 Featured (搜索 + 分类筛选 + 无限滚动) ───────────────────────────────
function Featured({ theme, mult, dens, articles, saved, onToggleSave, onOpen,
                    categories, history: history0, timeFilters, onKeyboard }) {
  const [scrollY, setScrollY] = useS(0);
  const [searchActive, setSearchActive] = useS(false);
  const [query, setQuery] = useS('');
  const [catKey, setCatKey] = useS('all');
  const [timeKey, setTimeKey] = useS(null);
  const [count, setCount] = useS(6);
  const [loadingMore, setLoadingMore] = useS(false);
  const [browseLoading, setBrowseLoading] = useS(false);
  const [history, setHistory] = useS(history0);
  const scrollRef = useR(null);
  const inputRef = useR(null);
  const loadingRef = useR(false);

  const cat = categories.find((c) => c.key === catKey) || categories[0];
  const pool = articles.filter((a) => !cat.match || a.section === cat.match);

  useE(() => { onKeyboard && onKeyboard(searchActive); }, [searchActive]);

  const changeCat = (k) => {
    setCatKey(k); setCount(6); setBrowseLoading(true);
    if (scrollRef.current) scrollRef.current.scrollTop = 0;
    setTimeout(() => setBrowseLoading(false), 450);
  };

  const handleScroll = (e) => {
    const el = e.target; setScrollY(el.scrollTop);
    if (searchActive || browseLoading) return;
    const nearBottom = el.scrollHeight - el.scrollTop - el.clientHeight < 140;
    if (nearBottom && !loadingRef.current && count < pool.length) {
      loadingRef.current = true; setLoadingMore(true);
      setTimeout(() => {
        setCount((c) => Math.min(c + 4, pool.length));
        setLoadingMore(false); loadingRef.current = false;
      }, 750);
    }
  };

  const q = query.trim();
  const results = q.length >= 2
    ? articles.filter((a) => (a.title + a.summary).toLowerCase().includes(q.toLowerCase()))
    : [];

  const enterSearch = () => setSearchActive(true);
  const exitSearch = () => { setSearchActive(false); setQuery(''); };
  const pickHistory = (term) => { setQuery(term); inputRef.current && inputRef.current.focus(); };

  // ── SEARCH MODE ──────────────────────────────────────────────────────
  if (searchActive) {
    let body;
    if (q.length < 2) {
      body = (
        <div style={{ padding: '20px 16px' }}>
          <div style={{ display: 'flex', alignItems: 'center', marginBottom: 14 }}>
            <span style={{ flex: 1, color: theme.onSurface, fontSize: 14 * mult, fontWeight: 600 }}>历史搜索</span>
            {history.length > 0 && (
              <button onClick={() => setHistory([])} className="aih-iconbtn"
                style={{ border: 'none', background: 'transparent', color: theme.primary, cursor: 'pointer',
                  fontSize: 13 * mult, fontWeight: 600, padding: '4px 6px', borderRadius: 8 }}>清除</button>
            )}
          </div>
          {history.length > 0 ? (
            <div style={{ display: 'flex', flexWrap: 'wrap', gap: 8 }}>
              {history.map((h) => (
                <button key={h} onClick={() => pickHistory(h)} className="aih-pressable"
                  style={{ display: 'inline-flex', alignItems: 'center', gap: 6, cursor: 'pointer',
                    background: theme.chipBg, color: theme.chipText, border: 'none', borderRadius: 100,
                    padding: '8px 14px', fontSize: 13 * mult }}>
                  <Icon name="history" size={16} color={theme.onSurfaceMuted} />{h}
                </button>
              ))}
            </div>
          ) : (
            <div style={{ color: theme.onSurfaceMuted, fontSize: 13 * mult }}>暂无历史搜索</div>
          )}
        </div>
      );
    } else if (results.length === 0) {
      body = (
        <StateView theme={theme} mult={mult} icon="search_off"
          title="未找到相关资讯" desc={`未找到与“${q}”相关的资讯，换个关键词试试？`} />
      );
    } else {
      body = (
        <div>
          <div style={{ color: theme.onSurfaceMuted, fontSize: 13 * mult, padding: '14px 18px 8px' }}>
            搜索“{q}”的结果 · {results.length} 条
          </div>
          <div style={{ paddingBottom: 8 }}>
            <ChipRow>
              {timeFilters.map((tf) => (
                <FilterChip key={tf} label={tf} selected={timeKey === tf} theme={theme} mult={mult}
                  onClick={() => setTimeKey(timeKey === tf ? null : tf)} />
              ))}
            </ChipRow>
          </div>
          <div style={{ display: 'flex', flexDirection: 'column', gap: dens.listGap, padding: '8px 16px 24px' }}>
            {results.map((a) => (
              <NewsCard key={a.id} article={a} theme={theme} mult={mult} dens={dens}
                saved={saved.has(a.id)} onToggleSave={onToggleSave} onOpen={onOpen} />
            ))}
          </div>
        </div>
      );
    }
    return (
      <div style={{ display: 'flex', flexDirection: 'column', height: '100%' }}>
        <SearchAppBar theme={theme} mult={mult} value={query} inputRef={inputRef}
          onChange={setQuery} onBack={exitSearch} onClear={() => setQuery('')} />
        <div ref={scrollRef} onScroll={(e) => setScrollY(e.target.scrollTop)}
          style={{ flex: 1, overflowY: 'auto', background: theme.bg }}>
          {body}
        </div>
      </div>
    );
  }

  // ── BROWSE MODE ──────────────────────────────────────────────────────
  return (
    <div style={{ display: 'flex', flexDirection: 'column', height: '100%' }}>
      <TopAppBar variant="small" title="精选" scrollY={scrollY} theme={theme} mult={mult}
        actions={[{ icon: 'tune', label: '筛选/排序' }]} />
      <div ref={scrollRef} onScroll={handleScroll}
        style={{ flex: 1, overflowY: 'auto', background: theme.bg }}>
        <div style={{ padding: '8px 16px 8px' }}>
          <SearchField theme={theme} mult={mult} onTap={enterSearch} />
        </div>
        <div style={{ paddingBottom: 8 }}>
          <ChipRow>
            {categories.map((c) => (
              <FilterChip key={c.key} label={c.label} selected={c.key === catKey} theme={theme} mult={mult}
                onClick={() => changeCat(c.key)} />
            ))}
          </ChipRow>
        </div>
        {browseLoading ? (
          <SkeletonFeed theme={theme} dens={dens} count={4} />
        ) : (
          <div style={{ display: 'flex', flexDirection: 'column', gap: dens.listGap, padding: '8px 16px 0' }}>
            {pool.slice(0, count).map((a, i) => (
              <NewsCard key={a.id + '_' + i} article={a} theme={theme} mult={mult} dens={dens}
                saved={saved.has(a.id)} onToggleSave={onToggleSave} onOpen={onOpen} />
            ))}
            <LoadMore theme={theme} mult={mult} done={count >= pool.length} />
          </div>
        )}
      </div>
    </div>
  );
}

// ── 关注 (关键词订阅聚合流) ──────────────────────────────────────────────────
function matchHit(article, subs) {
  const hay = (article.title + article.summary + article.source).toLowerCase();
  return subs.find((kw) => hay.includes(kw.toLowerCase())) || null;
}
function Following({ theme, mult, dens, articles, subs, onRemove, onAddOpen, saved, onToggleSave, onOpen }) {
  const [scrollY, setScrollY] = useS(0);
  const [collapsed, setCollapsed] = useS(false);
  const scrollRef = useR(null);

  // merged stream: any article hitting a subscribed keyword, deduped, recent-first
  const stream = articles
    .map((a) => ({ a, hit: matchHit(a, subs) }))
    .filter((x) => x.hit);

  // empty state — no subscriptions
  if (subs.length === 0) {
    return (
      <div style={{ display: 'flex', flexDirection: 'column', height: '100%' }}>
        <TopAppBar variant="small" title="关注" scrollY={0} theme={theme} mult={mult} />
        <div style={{ flex: 1, overflowY: 'auto', background: theme.bg, display: 'flex',
          flexDirection: 'column', alignItems: 'center', justifyContent: 'center', textAlign: 'center',
          padding: '40px', gap: 8 }}>
          <div style={{ width: 104, height: 104, borderRadius: 52, display: 'flex', alignItems: 'center',
            justifyContent: 'center', background: theme.primaryContainer, marginBottom: 10 }}>
            <Icon name="travel_explore" size={50} weight={300} color={theme.onPrimaryContainer} />
          </div>
          <div style={{ color: theme.onSurface, fontSize: 16 * mult, fontWeight: 700 }}>还没有关注任何关键词</div>
          <div style={{ color: theme.onSurfaceMuted, ...scaleType(TYPE.body, mult), maxWidth: 260 }}>
            添加 OpenAI、RAG 等关键词，实时追踪相关动态。
          </div>
          <button onClick={onAddOpen} className="aih-pressable"
            style={{ marginTop: 14, border: 'none', cursor: 'pointer', background: theme.primary,
              color: theme.onPrimary, borderRadius: 100, padding: '12px 24px', fontSize: 15 * mult,
              fontWeight: 600, display: 'inline-flex', alignItems: 'center', gap: 8, boxShadow: theme.shadow }}>
            <Icon name="add" size={20} color={theme.onPrimary} /> 添加关键词
          </button>
        </div>
      </div>
    );
  }

  return (
    <div style={{ display: 'flex', flexDirection: 'column', height: '100%' }}>
      <TopAppBar variant="small" title="关注" scrollY={scrollY} theme={theme} mult={mult}
        actions={[{ icon: collapsed ? 'expand_more' : 'expand_less', label: '管理', onClick: () => setCollapsed((v) => !v) }]} />
      <div ref={scrollRef} onScroll={(e) => setScrollY(e.target.scrollTop)}
        style={{ flex: 1, overflowY: 'auto', background: theme.bg }}>
        {/* subscription management area */}
        <div style={{ padding: '8px 0 4px' }}>
          <div style={{ display: 'flex', alignItems: 'center', padding: '4px 16px 8px' }}>
            <span style={{ flex: 1, color: theme.onSurfaceMuted, fontSize: 14 * mult, fontWeight: 700 }}>我的订阅词</span>
            <button onClick={onAddOpen} className="aih-iconbtn"
              style={{ border: 'none', background: 'transparent', color: theme.primary, cursor: 'pointer',
                fontSize: 13 * mult, fontWeight: 600, padding: '6px 8px', borderRadius: 8,
                display: 'inline-flex', alignItems: 'center', gap: 3 }}>
              <Icon name="add" size={17 * mult} color={theme.primary} /> 添加
            </button>
          </div>
          {!collapsed && (
            <ChipRow>
              {subs.map((kw) => (
                <InputChip key={kw} label={kw} theme={theme} mult={mult} onDelete={() => onRemove(kw)} />
              ))}
            </ChipRow>
          )}
        </div>
        <div style={{ height: 1, background: theme.divider, margin: '12px 16px' }} />
        {/* merged stream header */}
        <div style={{ padding: '0 18px 4px' }}>
          <div style={{ color: theme.onSurface, fontSize: 16 * mult, fontWeight: 700 }}>我的关注流</div>
          <div style={{ color: theme.onSurfaceMuted, fontSize: 12 * mult, marginTop: 2 }}>
            已合并 {subs.length} 个关键词的最新动态
          </div>
        </div>
        {/* cards */}
        <div style={{ display: 'flex', flexDirection: 'column', gap: dens.listGap, padding: '10px 16px 0' }}>
          {stream.map(({ a, hit }) => (
            <NewsCard key={a.id} article={a} theme={theme} mult={mult} dens={dens} showChip={false} hit={hit}
              saved={saved.has(a.id)} onToggleSave={onToggleSave} onOpen={onOpen} />
          ))}
          <LoadMore theme={theme} mult={mult} done={true} />
        </div>
      </div>
    </div>
  );
}

// ── 添加关键词 BottomSheet 内容 ─────────────────────────────────────────────
function AddKeywordSheet({ theme, mult, recommended, subs, onAdd, onClose }) {
  const [val, setVal] = useS('');
  const inputRef = useR(null);
  const commit = (kw) => { const k = kw.trim(); if (!k) return; onAdd(k); setVal(''); };
  return (
    <div>
      <div style={{ color: theme.onSurface, fontSize: 18 * mult, fontWeight: 700, marginBottom: 16 }}>添加关键词</div>
      <div style={{ display: 'flex', alignItems: 'center', gap: 8,
        background: theme.mode === 'dark' ? 'rgba(255,255,255,0.06)' : '#F0F0F0',
        borderRadius: 14, padding: '0 14px', height: 50, marginBottom: 18 }}>
        <Icon name="search" size={20} color={theme.onSurfaceMuted} />
        <input ref={inputRef} value={val} onChange={(e) => setVal(e.target.value)} autoFocus
          onKeyDown={(e) => e.key === 'Enter' && commit(val)}
          placeholder="输入关键词，如 OpenAI"
          style={{ flex: 1, border: 'none', outline: 'none', background: 'transparent',
            fontSize: 15 * mult, color: theme.onSurface, fontFamily: 'inherit', minWidth: 0 }} />
      </div>
      <div style={{ color: theme.onSurfaceMuted, fontSize: 13 * mult, fontWeight: 600, marginBottom: 10 }}>推荐关键词</div>
      <div style={{ display: 'flex', flexWrap: 'wrap', gap: 8, marginBottom: 22 }}>
        {recommended.map((kw) => {
          const added = subs.includes(kw);
          return (
            <button key={kw} disabled={added} onClick={() => commit(kw)} className="aih-pressable"
              style={{ display: 'inline-flex', alignItems: 'center', gap: 4, cursor: added ? 'default' : 'pointer',
                background: added ? 'transparent' : theme.chipBg, color: added ? theme.onSurfaceMuted : theme.onSurface,
                border: `1px solid ${theme.outline}`, borderRadius: 100, padding: '8px 14px', fontSize: 13.5 * mult,
                opacity: added ? 0.5 : 1 }}>
              <Icon name={added ? 'check' : 'add'} size={15} color={added ? theme.onSurfaceMuted : theme.primary} />{kw}
            </button>
          );
        })}
      </div>
      <button onClick={() => { commit(val); onClose(); }} className="aih-pressable"
        style={{ width: '100%', border: 'none', cursor: 'pointer', background: theme.primary,
          color: theme.onPrimary, borderRadius: 100, padding: '14px', fontSize: 15 * mult, fontWeight: 600,
          boxShadow: theme.shadow }}>
        确认添加
      </button>
    </div>
  );
}

// ── 我的 Profile (分组设置列表) ──────────────────────────────────────────────
function ChevR({ theme, mult }) { return <Icon name="chevron_right" size={20 * mult} color={theme.onSurfaceMuted} />; }

function Profile({ theme, mult, savedCount, appearance, onAppearance, fontLabel, onFontTap,
                   cacheSize, onClearCache, onOpenSaved, onOpenAbout }) {
  const [scrollY, setScrollY] = useS(0);
  const scrollRef = useR(null);
  return (
    <div style={{ display: 'flex', flexDirection: 'column', height: '100%' }}>
      <TopAppBar variant="small" title="我的" scrollY={scrollY} theme={theme} mult={mult} />
      <div ref={scrollRef} onScroll={(e) => setScrollY(e.target.scrollTop)}
        style={{ flex: 1, overflowY: 'auto', background: theme.bg }}>
        <div style={{ padding: '4px 0 28px' }}>
          {/* 外观 */}
          <SettingsGroup title="外观" theme={theme} mult={mult}>
            <div style={{ padding: '12px 16px', borderBottom: `1px solid ${theme.divider}` }}>
              <div style={{ display: 'flex', alignItems: 'center', gap: 16, marginBottom: 12 }}>
                <Icon name="dark_mode" size={24} color={theme.onSurfaceMuted} />
                <span style={{ flex: 1, color: theme.onSurface, fontSize: 16 * mult }}>深色模式</span>
              </div>
              <SegmentedButtons theme={theme} mult={mult} value={appearance} onChange={onAppearance}
                options={[{ value: 'system', label: '跟随系统' }, { value: 'light', label: '浅色' }, { value: 'dark', label: '深色' }]} />
            </div>
            <SettingsRow icon="format_size" title="字体大小" theme={theme} mult={mult} onClick={onFontTap} last
              right={<>{fontLabel}<ChevR theme={theme} mult={mult} /></>} />
          </SettingsGroup>

          {/* 内容 */}
          <SettingsGroup title="内容" theme={theme} mult={mult}>
            <SettingsRow icon="bookmark" iconColor={theme.primary} title="我的收藏" theme={theme} mult={mult}
              onClick={onOpenSaved} last right={<>{savedCount} 篇<ChevR theme={theme} mult={mult} /></>} />
          </SettingsGroup>

          {/* 通知推送 */}
          <SettingsGroup title="通知推送" theme={theme} mult={mult}>
            <SettingsRow icon="notifications" title="每日日报推送" subtitle="每天早 8 点推送新日报"
              theme={theme} mult={mult} onClick={() => {}} last
              right={<>每日 8:00<ChevR theme={theme} mult={mult} /></>} />
          </SettingsGroup>

          {/* 通用 */}
          <SettingsGroup title="通用" theme={theme} mult={mult}>
            <SettingsRow icon="delete" title="清除缓存" theme={theme} mult={mult} onClick={onClearCache}
              right={<>约 {cacheSize} MB</>} />
            <SettingsRow icon="info" title="关于我们" theme={theme} mult={mult} onClick={onOpenAbout} last
              right={<>v1.0.0<ChevR theme={theme} mult={mult} /></>} />
          </SettingsGroup>
        </div>
      </div>
    </div>
  );
}

// ── 我的收藏 子页 ────────────────────────────────────────────────────────────
function SavedList({ theme, mult, dens, articles, saved, onToggleSave, onOpen, onBack }) {
  const [scrollY, setScrollY] = useS(0);
  const items = articles.filter((a) => saved.has(a.id));
  return (
    <div style={{ display: 'flex', flexDirection: 'column', height: '100%', background: theme.bg }}>
      <TopAppBar variant="small" title="我的收藏" scrollY={scrollY} theme={theme} mult={mult}
        leading={{ icon: 'arrow_back', label: '返回', onClick: onBack }} />
      <div onScroll={(e) => setScrollY(e.target.scrollTop)} style={{ flex: 1, overflowY: 'auto', background: theme.bg }}>
        {items.length === 0 ? (
          <EmptyState theme={theme} mult={mult} icon="bookmarks"
            title="还没有收藏的文章" desc="点击文章卡片右下角的书签图标，把感兴趣的内容存到这里。" />
        ) : (
          <div style={{ display: 'flex', flexDirection: 'column', gap: dens.listGap, padding: '12px 16px 24px' }}>
            {items.map((a) => (
              <NewsCard key={a.id} article={a} theme={theme} mult={mult} dens={dens}
                saved={saved.has(a.id)} onToggleSave={onToggleSave} onOpen={onOpen} />
            ))}
          </div>
        )}
      </div>
    </div>
  );
}

// ── 关于页 ──────────────────────────────────────────────────────────────────
function AboutPage({ theme, mult, onBack }) {
  const [scrollY, setScrollY] = useS(0);
  return (
    <div style={{ display: 'flex', flexDirection: 'column', height: '100%', background: theme.bg }}>
      <TopAppBar variant="small" title="关于我们" scrollY={scrollY} theme={theme} mult={mult}
        leading={{ icon: 'arrow_back', label: '返回', onClick: onBack }} />
      <div onScroll={(e) => setScrollY(e.target.scrollTop)} style={{ flex: 1, overflowY: 'auto', background: theme.bg }}>
        <div style={{ display: 'flex', flexDirection: 'column', alignItems: 'center', textAlign: 'center', padding: '48px 32px' }}>
          <div style={{ width: 80, height: 80, borderRadius: 22, background: theme.primary,
            display: 'flex', alignItems: 'center', justifyContent: 'center', marginBottom: 18, boxShadow: theme.shadowHi }}>
            <Icon name="bolt" size={46} fill={1} color={theme.onPrimary} />
          </div>
          <div style={{ color: theme.onSurface, fontSize: 22 * mult, fontWeight: 700, letterSpacing: 0.5 }}>AI HOT</div>
          <div style={{ color: theme.onSurfaceMuted, fontSize: 13 * mult, marginTop: 4 }}>版本 1.0.0</div>
          <div style={{ color: theme.onSurfaceBody, fontSize: 14 * mult, lineHeight: 1.6, marginTop: 18, maxWidth: 280 }}>
            AI HOT 聚合每日 AI 领域热点资讯，按版块整理、按关键词订阅，帮你用最少的时间掌握行业全貌。
          </div>
        </div>
      </div>
    </div>
  );
}

// ── 文章详情 ────────────────────────────────────────────────────────────────
function ArticleDetail({ theme, mult, article, saved, onToggleSave, onBack }) {
  const [scrollY, setScrollY] = useS(0);
  const scrollRef = useR(null);
  return (
    <div style={{ display: 'flex', flexDirection: 'column', height: '100%', background: theme.bg }}>
      <TopAppBar title={article.title} scrollY={Math.max(scrollY, 60)} theme={theme} mult={mult}
        leading={{ icon: 'arrow_back', label: '返回', onClick: onBack }}
        actions={[{ icon: 'ios_share', label: '分享' },
          { icon: 'bookmark', label: '收藏', active: saved, onClick: () => onToggleSave(article.id) }]} />
      <div ref={scrollRef} onScroll={(e) => setScrollY(e.target.scrollTop)}
        style={{ flex: 1, overflowY: 'auto', background: theme.bg }}>
        <div style={{ padding: '8px 20px 40px', display: 'flex', flexDirection: 'column', gap: 16 }}>
          <div style={{ display: 'flex', gap: 8, alignItems: 'center' }}>
            <Chip label={article.section} theme={theme} mult={mult} tone="accent" />
            <span style={{ color: theme.onSurfaceMuted, fontSize: 12 * mult }}>{article.read}</span>
          </div>
          <h1 style={{ margin: 0, color: theme.onSurface, fontSize: 24 * mult, fontWeight: 700, lineHeight: 1.3,
            textWrap: 'pretty' }}>{article.title}</h1>
          <div style={{ display: 'flex', alignItems: 'center', gap: 10, paddingBottom: 4,
            borderBottom: `1px solid ${theme.divider}` }}>
            <div style={{ width: 36, height: 36, borderRadius: 18, background: theme.primaryContainer,
              color: theme.onPrimaryContainer, display: 'flex', alignItems: 'center', justifyContent: 'center',
              fontSize: 15, fontWeight: 700 }}>{article.source[0]}</div>
            <div style={{ flex: 1 }}>
              <div style={{ color: theme.onSurface, fontSize: 14 * mult, fontWeight: 600 }}>{article.source}</div>
              <div style={{ color: theme.onSurfaceMuted, fontSize: 12 * mult }}>{article.time}</div>
            </div>
            <button className="aih-pressable" style={{ border: `1px solid ${theme.primary}`, background: 'transparent',
              color: theme.primary, borderRadius: 100, padding: '6px 16px', fontSize: 13 * mult, fontWeight: 600, cursor: 'pointer' }}>
              关注</button>
          </div>
          {article.body.map((p, i) => (
            <p key={i} style={{ margin: 0, color: theme.onSurfaceBody, fontSize: 16 * mult, lineHeight: 1.75,
              textWrap: 'pretty' }}>{p}</p>
          ))}
          <div style={{ marginTop: 8, padding: '14px 16px', background: theme.surface, borderRadius: 12,
            border: `1px solid ${theme.outline}`, color: theme.onSurfaceMuted, fontSize: 12 * mult, lineHeight: 1.6 }}>
            示例内容，仅用于设计演示，不代表真实报道。
          </div>
        </div>
      </div>
    </div>
  );
}

// ── 资讯详情 (WebView 样式) ───────────────────────────────────────────────────
function WebViewDetail({ theme, mult, article, saved, onToggleSave, onBack, loadFail }) {
  const domain = domainOf(article.source);
  const [progress, setProgress] = useS(0);
  const [loading, setLoading] = useS(!loadFail);
  const [failed, setFailed] = useS(loadFail);
  const [snack, setSnack] = useS(null);
  const timers = useR([]);

  const startLoad = () => {
    timers.current.forEach(clearTimeout); timers.current = [];
    setFailed(false); setLoading(true); setProgress(0);
    [[120, 18], [320, 42], [600, 70], [880, 92], [1150, 100]].forEach(([ms, p]) =>
      timers.current.push(setTimeout(() => setProgress(p), ms)));
    timers.current.push(setTimeout(() => setLoading(false), 1320));
  };
  useE(() => {
    if (loadFail) { setFailed(true); setLoading(false); setProgress(0); return; }
    startLoad();
    return () => timers.current.forEach(clearTimeout);
  }, []);

  const handleSave = () => {
    const willSave = !saved;
    onToggleSave(article.id);
    setSnack(willSave ? '已添加到收藏' : '已取消收藏');
    setTimeout(() => setSnack(null), 2200);
  };
  const fireSnack = (msg) => { setSnack(msg); setTimeout(() => setSnack(null), 2200); };

  // simulated English blog content
  const enParas = [
    `${article.source} — In a move closely watched across the AI industry, the team behind today's announcement laid out what it calls a meaningful step forward, pairing concrete benchmark gains with a clearer story about real-world deployment.`,
    `According to the post, the headline result is not a single number but a combination of efficiency, reliability, and developer ergonomics. Early testers describe the experience as noticeably smoother, though independent reproduction is still pending.`,
    `"We wanted to ship something that holds up outside the leaderboard," the team writes, emphasizing that production behavior — latency, cost, and predictability — guided most of the design decisions rather than raw accuracy alone.`,
    `Analysts note that the broader trend points toward consolidation: capabilities that once required bespoke pipelines are increasingly folded into a single, well-documented interface. Whether that lowers the barrier for smaller teams remains an open question.`,
    `The full technical report, along with sample code and evaluation scripts, is available on the official blog. The company says a broader rollout will follow in the coming weeks.`,
  ];

  const actions = [
    { icon: saved ? 'bookmark' : 'bookmark_border', label: '收藏', active: saved, onClick: handleSave },
    { icon: 'image', label: '分享', onClick: () => fireSnack('已生成分享图') },
    { icon: 'open_in_new', label: '浏览器', onClick: () => fireSnack(`即将在浏览器打开 ${domain}`) },
    { icon: 'content_copy', label: '复制', onClick: () => fireSnack('链接已复制') },
  ];

  return (
    <div style={{ display: 'flex', flexDirection: 'column', height: '100%', background: theme.surface, position: 'relative' }}>
      {/* top bar */}
      <div style={{ display: 'flex', alignItems: 'center', height: 56, padding: '0 4px', background: theme.appBar,
        flexShrink: 0, position: 'relative', zIndex: 5 }}>
        <button onClick={onBack} className="aih-iconbtn" aria-label="返回"
          style={{ width: 48, height: 48, borderRadius: 24, border: 'none', background: 'transparent',
            display: 'flex', alignItems: 'center', justifyContent: 'center', cursor: 'pointer', color: theme.onSurface }}>
          <Icon name="arrow_back" size={24} color={theme.onSurface} />
        </button>
        <div style={{ flex: 1, minWidth: 0, display: 'flex', alignItems: 'center', gap: 5, padding: '0 4px' }}>
          <Icon name="lock" size={13} color={theme.onSurfaceMuted} />
          <span style={{ color: theme.onSurfaceMuted, fontSize: 14 * mult, whiteSpace: 'nowrap',
            overflow: 'hidden', textOverflow: 'ellipsis' }}>{domain}</span>
        </div>
        <div style={{ width: 8 }} />
      </div>

      {/* linear progress */}
      <div style={{ height: 3, background: loading ? theme.primaryContainer : 'transparent', flexShrink: 0,
        position: 'relative', overflow: 'hidden' }}>
        {loading && (
          <div style={{ position: 'absolute', left: 0, top: 0, bottom: 0, width: `${progress}%`,
            background: theme.primary, borderRadius: '0 2px 2px 0', transition: 'width .3s ease' }} />
        )}
      </div>

      {/* webview body / error */}
      <div style={{ flex: 1, overflowY: 'auto', background: theme.surface }}>
        {failed ? (
          <div style={{ display: 'flex', flexDirection: 'column', alignItems: 'center', justifyContent: 'center',
            textAlign: 'center', minHeight: '100%', padding: '60px 40px', gap: 8 }}>
            <Icon name="wifi_off" size={48} color={theme.onSurfaceMuted} weight={300} />
            <div style={{ color: theme.onSurface, fontSize: 16 * mult, fontWeight: 700, marginTop: 8 }}>页面加载失败</div>
            <div style={{ color: theme.onSurfaceMuted, ...scaleType(TYPE.body, mult), maxWidth: 250 }}>
              请检查网络后重试，或在浏览器中打开。
            </div>
            <div style={{ display: 'flex', gap: 10, marginTop: 16 }}>
              <button onClick={startLoad} className="aih-pressable"
                style={{ border: 'none', cursor: 'pointer', background: theme.primary, color: theme.onPrimary,
                  borderRadius: 100, padding: '10px 22px', fontSize: 14 * mult, fontWeight: 600,
                  display: 'inline-flex', alignItems: 'center', gap: 6 }}>
                <Icon name="refresh" size={18} color={theme.onPrimary} />重试
              </button>
              <button onClick={() => fireSnack(`即将在浏览器打开 ${domain}`)} className="aih-pressable"
                style={{ border: `1px solid ${theme.outline}`, cursor: 'pointer', background: 'transparent',
                  color: theme.onSurface, borderRadius: 100, padding: '10px 18px', fontSize: 14 * mult, fontWeight: 600,
                  display: 'inline-flex', alignItems: 'center', gap: 6 }}>
                <Icon name="open_in_new" size={18} color={theme.onSurface} />在浏览器打开
              </button>
            </div>
          </div>
        ) : (
          <div style={{ opacity: loading ? 0.4 : 1, transition: 'opacity .3s ease' }}>
            {/* hero image placeholder */}
            <div style={{ height: 200, background: `linear-gradient(135deg, ${theme.primary}, ${theme.onPrimaryContainer})`,
              display: 'flex', alignItems: 'flex-end', padding: 20, position: 'relative' }}>
              <Icon name="image" size={40} color="rgba(255,255,255,0.35)"
                style={{ position: 'absolute', top: 16, right: 18 }} />
              <span style={{ color: '#fff', fontSize: 11 * mult, letterSpacing: 1, textTransform: 'uppercase',
                opacity: 0.85, fontWeight: 600 }}>{article.section} · {domain}</span>
            </div>
            <div style={{ padding: '20px 22px 32px', fontFamily: 'Georgia, "Times New Roman", serif' }}>
              <h1 style={{ margin: '0 0 6px', color: theme.onSurface, fontSize: 27 * mult, fontWeight: 700,
                lineHeight: 1.25, textWrap: 'pretty' }}>{article.title}</h1>
              <div style={{ color: theme.onSurfaceMuted, fontSize: 13 * mult, margin: '0 0 20px',
                fontFamily: 'Roboto, sans-serif', display: 'flex', alignItems: 'center', gap: 8 }}>
                <span>By {article.source}</span><span>·</span><span>{article.read}</span>
              </div>
              {enParas.map((p, i) => (
                <p key={i} style={{ margin: '0 0 18px', color: theme.onSurfaceBody, fontSize: 17 * mult,
                  lineHeight: 1.8, textWrap: 'pretty' }}>{p}</p>
              ))}
              <div style={{ borderTop: `1px solid ${theme.divider}`, marginTop: 8, paddingTop: 16,
                color: theme.onSurfaceMuted, fontSize: 12 * mult, fontFamily: 'Roboto, sans-serif' }}>
                © {domain} · 示例网页内容，仅用于设计演示。
              </div>
            </div>
          </div>
        )}
      </div>

      {/* bottom action bar */}
      <div style={{ display: 'flex', height: 60, borderTop: `1px solid ${theme.divider}`, background: theme.navBar,
        flexShrink: 0 }}>
        {actions.map((act) => (
          <button key={act.label} onClick={act.onClick} className="aih-navitem"
            style={{ flex: 1, border: 'none', background: 'transparent', cursor: 'pointer', display: 'flex',
              flexDirection: 'column', alignItems: 'center', justifyContent: 'center', gap: 3,
              color: act.active ? theme.primary : theme.onSurfaceBody }}>
            <Icon name={act.icon} size={23} fill={act.active ? 1 : 0}
              color={act.active ? theme.primary : theme.onSurfaceBody} />
            <span style={{ fontSize: 10 * mult, fontWeight: act.active ? 600 : 500 }}>{act.label}</span>
          </button>
        ))}
      </div>

      {/* snackbar */}
      {snack && (
        <div style={{ position: 'absolute', left: 16, right: 16, bottom: 72, zIndex: 10,
          background: theme.mode === 'dark' ? '#E7E9EA' : '#2B2F33', color: theme.mode === 'dark' ? '#1A1A1A' : '#fff',
          borderRadius: 12, padding: '14px 18px', fontSize: 14 * mult, boxShadow: theme.shadowHi,
          display: 'flex', alignItems: 'center', gap: 10, animation: 'aih-fadeup .2s ease both' }}>
          <Icon name="check_circle" size={20} fill={1} color={theme.primary} />
          <span style={{ flex: 1 }}>{snack}</span>
        </div>
      )}
    </div>
  );
}

// ── AI 日历 · 日报存档 ────────────────────────────────────────────────────────
function buildMonthGrid(year, month) {
  // month is 1-indexed. Returns array of cells (null for padding) Mon-first.
  const first = new Date(year, month - 1, 1);
  const daysInMonth = new Date(year, month, 0).getDate();
  let startDow = first.getDay(); // 0=Sun
  startDow = (startDow + 6) % 7; // Mon=0
  const cells = [];
  for (let i = 0; i < startDow; i++) cells.push(null);
  for (let d = 1; d <= daysInMonth; d++) cells.push(d);
  while (cells.length % 7 !== 0) cells.push(null);
  return cells;
}
function CalendarArchive({ theme, mult, dens, archive, monthNames, total, today, onBack, onOpenDigest }) {
  const [scrollY, setScrollY] = useS(0);
  const [ym, setYm] = useS({ y: today.y, m: today.m });
  const [selected, setSelected] = useS({ ...today });
  const scrollRef = useR(null);
  const rowRefs = useR({});

  const cells = buildMonthGrid(ym.y, ym.m);
  const weekdays = ['一', '二', '三', '四', '五', '六', '日'];
  const hasDigest = (d) => archive.some((a) => a.y === ym.y && a.m === ym.m && a.d === d);
  const monthArchive = archive.filter((a) => a.y === ym.y && a.m === ym.m);

  const shiftMonth = (delta) => {
    let m = ym.m + delta, y = ym.y;
    if (m < 1) { m = 12; y--; } else if (m > 12) { m = 1; y++; }
    setYm({ y, m });
  };
  const selectDay = (d) => {
    if (!hasDigest(d)) return;
    setSelected({ y: ym.y, m: ym.m, d });
    const key = `${ym.y}-${ym.m}-${d}`;
    const el = rowRefs.current[key];
    if (el && scrollRef.current) {
      scrollRef.current.scrollTo({ top: el.offsetTop - 80, behavior: 'smooth' });
    }
  };
  const isToday = (d) => ym.y === today.y && ym.m === today.m && d === today.d;
  const isSel = (d) => selected.y === ym.y && selected.m === ym.m && d === selected.d;

  return (
    <div style={{ display: 'flex', flexDirection: 'column', height: '100%', background: theme.bg }}>
      {/* top bar */}
      <div style={{ background: theme.appBar, position: 'sticky', top: 0, zIndex: 20,
        boxShadow: scrollY > 4 ? theme.shadow : 'none' }}>
        <div style={{ display: 'flex', alignItems: 'center', height: 56, padding: '0 4px' }}>
          <button onClick={onBack} className="aih-iconbtn" aria-label="返回"
            style={{ width: 48, height: 48, borderRadius: 24, border: 'none', background: 'transparent',
              display: 'flex', alignItems: 'center', justifyContent: 'center', cursor: 'pointer', color: theme.onSurface }}>
            <Icon name="arrow_back" size={24} color={theme.onSurface} />
          </button>
          <span style={{ flex: 1, color: theme.onSurface, fontSize: 18 * mult, fontWeight: 700,
            whiteSpace: 'nowrap', overflow: 'hidden', textOverflow: 'ellipsis' }}>AI 日历 · 日报存档</span>
        </div>
      </div>

      <div ref={scrollRef} onScroll={(e) => setScrollY(e.target.scrollTop)}
        style={{ flex: 1, overflowY: 'auto', background: theme.bg }}>
        {/* month switcher */}
        <div style={{ display: 'flex', alignItems: 'center', justifyContent: 'center', gap: 18, padding: '14px 16px 6px' }}>
          <button onClick={() => shiftMonth(-1)} className="aih-iconbtn" aria-label="上个月"
            style={{ width: 40, height: 40, borderRadius: 20, border: 'none', background: 'transparent',
              display: 'flex', alignItems: 'center', justifyContent: 'center', cursor: 'pointer', color: theme.onSurface }}>
            <Icon name="chevron_left" size={24} color={theme.onSurface} />
          </button>
          <span style={{ color: theme.onSurface, fontSize: 17 * mult, fontWeight: 700, minWidth: 130, textAlign: 'center' }}>
            {ym.y}年{monthNames[ym.m - 1]}
          </span>
          <button onClick={() => shiftMonth(1)} className="aih-iconbtn" aria-label="下个月"
            style={{ width: 40, height: 40, borderRadius: 20, border: 'none', background: 'transparent',
              display: 'flex', alignItems: 'center', justifyContent: 'center', cursor: 'pointer', color: theme.onSurface }}>
            <Icon name="chevron_right" size={24} color={theme.onSurface} />
          </button>
        </div>

        {/* calendar grid */}
        <div style={{ padding: '8px 12px 4px' }}>
          <div style={{ display: 'grid', gridTemplateColumns: 'repeat(7, 1fr)', marginBottom: 4 }}>
            {weekdays.map((w) => (
              <div key={w} style={{ textAlign: 'center', color: theme.onSurfaceMuted, fontSize: 12 * mult,
                fontWeight: 600, padding: '4px 0' }}>{w}</div>
            ))}
          </div>
          <div style={{ display: 'grid', gridTemplateColumns: 'repeat(7, 1fr)', rowGap: 2 }}>
            {cells.map((d, i) => {
              if (d === null) return <div key={i} />;
              const has = hasDigest(d), sel = isSel(d), tod = isToday(d);
              return (
                <div key={i} style={{ display: 'flex', justifyContent: 'center', padding: '3px 0' }}>
                  <button onClick={() => selectDay(d)} disabled={!has}
                    className={has ? 'aih-pressable' : ''}
                    style={{ width: 38, height: 38, borderRadius: 19, border: 'none', position: 'relative',
                      cursor: has ? 'pointer' : 'default',
                      background: sel ? theme.primary : (has ? theme.primaryContainer : 'transparent'),
                      color: sel ? theme.onPrimary : (has ? theme.onPrimaryContainer : theme.onSurfaceMuted),
                      opacity: has ? 1 : 0.4, fontSize: 14 * mult,
                      fontWeight: has ? 600 : 400,
                      outline: tod && !sel ? `2px solid ${theme.primary}` : 'none',
                      outlineOffset: -2,
                      display: 'flex', alignItems: 'center', justifyContent: 'center' }}>
                    {d}
                  </button>
                </div>
              );
            })}
          </div>
        </div>

        <div style={{ height: 1, background: theme.divider, margin: '12px 16px' }} />

        {/* archive list header */}
        <div style={{ display: 'flex', alignItems: 'baseline', gap: 8, padding: '0 18px 4px' }}>
          <span style={{ color: theme.onSurface, fontSize: 16 * mult, fontWeight: 700 }}>历史日报</span>
          <span style={{ color: theme.onSurfaceMuted, fontSize: 12 * mult }}>共 {total} 期</span>
        </div>

        {/* archive list */}
        {monthArchive.length === 0 ? (
          <div style={{ textAlign: 'center', color: theme.onSurfaceMuted, fontSize: 14 * mult, padding: '48px 20px' }}>
            该月暂无日报存档
          </div>
        ) : (
          <div style={{ margin: '10px 16px 24px', background: theme.surface, border: `1px solid ${theme.outline}`,
            borderRadius: 12, overflow: 'hidden', boxShadow: theme.shadow }}>
            {monthArchive.map((a, i) => {
              const key = `${a.y}-${a.m}-${a.d}`;
              const active = isSel(a.d);
              return (
                <button key={key} ref={(el) => (rowRefs.current[key] = el)}
                  onClick={() => { setSelected({ y: a.y, m: a.m, d: a.d }); onOpenDigest && onOpenDigest(a); }}
                  className="aih-pressable"
                  style={{ display: 'flex', alignItems: 'center', gap: 14, width: '100%', textAlign: 'left',
                    border: 'none', cursor: 'pointer', padding: '14px 14px',
                    background: active ? theme.primaryContainer : 'transparent',
                    borderBottom: i === monthArchive.length - 1 ? 'none' : `1px solid ${theme.divider}`,
                    transition: 'background .2s' }}>
                  {/* date stack */}
                  <div style={{ width: 44, flexShrink: 0, textAlign: 'center',
                    color: active ? theme.onPrimaryContainer : theme.primary }}>
                    <div style={{ fontSize: 12 * mult, fontWeight: 700 }}>{a.m}月</div>
                    <div style={{ fontSize: 22 * mult, fontWeight: 700, lineHeight: 1.1 }}>{a.d}</div>
                  </div>
                  <div style={{ flex: 1, minWidth: 0 }}>
                    <div style={{ display: 'inline-flex', alignItems: 'center', gap: 4, marginBottom: 5,
                      background: active ? 'rgba(255,255,255,0.18)' : theme.chipBg,
                      color: active ? theme.onPrimaryContainer : theme.chipText,
                      borderRadius: 6, padding: '2px 7px', fontSize: 11 * mult, fontWeight: 600 }}>
                      <Icon name="auto_awesome" size={12 * mult} fill={1}
                        color={active ? theme.onPrimaryContainer : theme.primary} /> AI 大事记
                    </div>
                    <div style={{ color: active ? theme.onPrimaryContainer : theme.onSurface, ...scaleType(TYPE.cardTitle, mult),
                      display: '-webkit-box', WebkitLineClamp: 2, WebkitBoxOrient: 'vertical', overflow: 'hidden',
                      textWrap: 'pretty' }}>{a.lead}</div>
                    <div style={{ color: active ? theme.onPrimaryContainer : theme.onSurfaceMuted, fontSize: 12 * mult,
                      marginTop: 4, opacity: active ? 0.8 : 1 }}>共 {a.sections} 个版块 · {a.count} 条资讯</div>
                  </div>
                  <Icon name="chevron_right" size={20} color={active ? theme.onPrimaryContainer : theme.onSurfaceMuted} />
                </button>
              );
            })}
          </div>
        )}
      </div>
    </div>
  );
}

Object.assign(window, { DailyFeed, Featured, Following, Profile, ArticleDetail, AddKeywordSheet, SavedList, AboutPage, WebViewDetail, CalendarArchive });
