/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.cdn.internal.manager.test;

import com.liferay.arquillian.extension.junit.bridge.junit.Arquillian;
import com.liferay.cdn.manager.CDNPurgeManager;
import com.liferay.counter.kernel.service.CounterLocalService;
import com.liferay.fragment.constants.FragmentConstants;
import com.liferay.fragment.model.FragmentEntry;
import com.liferay.fragment.service.FragmentEntryLocalService;
import com.liferay.layout.page.template.constants.LayoutPageTemplateEntryTypeConstants;
import com.liferay.layout.page.template.model.LayoutPageTemplateEntry;
import com.liferay.layout.page.template.service.LayoutPageTemplateEntryLocalService;
import com.liferay.layout.page.template.test.util.LayoutPageTemplateTestUtil;
import com.liferay.layout.test.util.ContentLayoutTestUtil;
import com.liferay.layout.test.util.LayoutTestUtil;
import com.liferay.layout.utility.page.kernel.constants.LayoutUtilityPageEntryConstants;
import com.liferay.layout.utility.page.model.LayoutUtilityPageEntry;
import com.liferay.layout.utility.page.service.LayoutUtilityPageEntryLocalService;
import com.liferay.petra.io.StreamUtil;
import com.liferay.petra.string.StringBundler;
import com.liferay.petra.string.StringPool;
import com.liferay.portal.configuration.test.util.CompanyConfigurationTemporarySwapper;
import com.liferay.portal.kernel.json.JSONArray;
import com.liferay.portal.kernel.json.JSONFactoryUtil;
import com.liferay.portal.kernel.json.JSONObject;
import com.liferay.portal.kernel.json.JSONUtil;
import com.liferay.portal.kernel.model.Group;
import com.liferay.portal.kernel.model.Layout;
import com.liferay.portal.kernel.model.VirtualHost;
import com.liferay.portal.kernel.service.LayoutLocalService;
import com.liferay.portal.kernel.service.LayoutSetLocalService;
import com.liferay.portal.kernel.service.ServiceContext;
import com.liferay.portal.kernel.service.VirtualHostLocalService;
import com.liferay.portal.kernel.test.TestInfo;
import com.liferay.portal.kernel.test.rule.AggregateTestRule;
import com.liferay.portal.kernel.test.util.GroupTestUtil;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.kernel.test.util.ServiceContextTestUtil;
import com.liferay.portal.kernel.test.util.TestPropsValues;
import com.liferay.portal.kernel.transaction.Propagation;
import com.liferay.portal.kernel.transaction.TransactionConfig;
import com.liferay.portal.kernel.transaction.TransactionInvokerUtil;
import com.liferay.portal.kernel.util.HashMapDictionaryBuilder;
import com.liferay.portal.kernel.util.LocaleUtil;
import com.liferay.portal.kernel.util.SetUtil;
import com.liferay.portal.kernel.util.StringUtil;
import com.liferay.portal.kernel.workflow.WorkflowConstants;
import com.liferay.portal.test.rule.FeatureFlag;
import com.liferay.portal.test.rule.Inject;
import com.liferay.portal.test.rule.LiferayIntegrationTestRule;
import com.liferay.portal.test.rule.PermissionCheckerMethodTestRule;
import com.liferay.segments.service.SegmentsExperienceLocalService;
import com.liferay.site.navigation.constants.SiteNavigationConstants;
import com.liferay.site.navigation.model.SiteNavigationMenu;
import com.liferay.site.navigation.service.SiteNavigationMenuItemLocalService;
import com.liferay.site.navigation.service.SiteNavigationMenuLocalService;
import com.liferay.style.book.model.StyleBookEntry;
import com.liferay.style.book.service.StyleBookEntryLocalService;

import com.sun.net.httpserver.HttpServer;

import java.io.InputStream;

import java.net.InetSocketAddress;

import java.util.Arrays;
import java.util.HashSet;
import java.util.Set;
import java.util.TreeMap;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.TimeUnit;

import org.junit.After;
import org.junit.Assert;
import org.junit.Before;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;
import org.junit.runner.RunWith;

/**
 * @author Gianmarco Brunialti Masera
 */
@FeatureFlag("LPD-107638")
@RunWith(Arquillian.class)
public class CDNPurgeManagerImplTest {

	@ClassRule
	@Rule
	public static final AggregateTestRule aggregateTestRule =
		new AggregateTestRule(
			new LiferayIntegrationTestRule(),
			PermissionCheckerMethodTestRule.INSTANCE);

	@Before
	public void setUp() throws Exception {
		_httpServer = HttpServer.create(
			new InetSocketAddress("127.0.0.1", 0), 0);

		_httpServer.createContext(
			"/purge",
			httpExchange -> {
				try (InputStream inputStream = httpExchange.getRequestBody()) {
					_bodies.add(
						new String(StreamUtil.toByteArray(inputStream)));
				}

				httpExchange.sendResponseHeaders(200, -1);

				httpExchange.close();
			});

		_httpServer.start();

		_companyConfigurationTemporarySwapper =
			_getCDNCompanyConfigurationTemporarySwapper();
	}

	@After
	public void tearDown() throws Exception {
		_companyConfigurationTemporarySwapper.close();

		_httpServer.stop(0);
	}

	@Test
	@TestInfo("LPD-118900")
	public void testPurgeByCacheTags() throws Throwable {
		long companyId = TestPropsValues.getCompanyId();

		Assert.assertTrue(_cdnPurgeManager.isEnabled(companyId));

		String cacheTag1 = RandomTestUtil.randomString();
		String cacheTag2 = RandomTestUtil.randomString();

		TransactionInvokerUtil.invoke(
			_transactionConfig,
			() -> {
				_cdnPurgeManager.purgeByCacheTags(
					Arrays.asList(cacheTag1), companyId);
				_cdnPurgeManager.purgeByCacheTags(
					Arrays.asList(cacheTag2), companyId);

				Assert.assertNull(_bodies.poll(1, TimeUnit.SECONDS));

				return null;
			});

		JSONObject jsonObject = JSONFactoryUtil.createJSONObject(
			_bodies.poll(30, TimeUnit.SECONDS));

		JSONArray jsonArray = jsonObject.getJSONArray("tags");

		Assert.assertEquals(cacheTag1, jsonArray.getString(0));
		Assert.assertEquals(cacheTag2, jsonArray.getString(1));

		Assert.assertNull(_bodies.poll(2, TimeUnit.SECONDS));

		String cacheTag3 = RandomTestUtil.randomString();

		Assert.assertThrows(
			IllegalStateException.class,
			() -> TransactionInvokerUtil.invoke(
				_transactionConfig,
				() -> {
					_cdnPurgeManager.purgeByCacheTags(
						Arrays.asList(cacheTag3), companyId);

					throw new IllegalStateException();
				}));

		Assert.assertNull(_bodies.poll(2, TimeUnit.SECONDS));
	}

	@FeatureFlag(enable = false, value = "LPD-107638")
	@Test
	@TestInfo("LPD-118900")
	public void testPurgeByCacheTagsWithFeatureFlagDisabled() throws Exception {
		long companyId = TestPropsValues.getCompanyId();

		Assert.assertFalse(_cdnPurgeManager.isEnabled(companyId));

		_cdnPurgeManager.purgeByCacheTags(
			Arrays.asList(RandomTestUtil.randomString()), companyId);

		Assert.assertNull(_bodies.poll(2, TimeUnit.SECONDS));
	}

	@Test
	@TestInfo("LPD-120667")
	public void testPurgeOnFragmentEntryLinkUpdate() throws Exception {
		Group group = GroupTestUtil.addGroup();

		FragmentEntry fragmentEntry =
			_fragmentEntryLocalService.addFragmentEntry(
				null, TestPropsValues.getUserId(), group.getGroupId(), 0,
				RandomTestUtil.randomString(), RandomTestUtil.randomString(),
				StringPool.BLANK,
				"<div>" + RandomTestUtil.randomString() + "</div>",
				StringPool.BLANK, false, "{fieldSets: []}", null, 0, false,
				false, FragmentConstants.TYPE_COMPONENT, null,
				WorkflowConstants.STATUS_APPROVED,
				ServiceContextTestUtil.getServiceContext(
					group.getGroupId(), TestPropsValues.getUserId()));

		Layout layout = LayoutTestUtil.addTypeContentPublishedLayout(
			group, RandomTestUtil.randomString(),
			WorkflowConstants.STATUS_APPROVED);

		Layout draftLayout = layout.fetchDraftLayout();

		_addFragmentEntryLinkToLayout(fragmentEntry, draftLayout);

		_pollBodies();

		try (CompanyConfigurationTemporarySwapper
				companyConfigurationTemporarySwapper =
					new CompanyConfigurationTemporarySwapper(
						TestPropsValues.getCompanyId(),
						"com.liferay.fragment.configuration." +
							"FragmentServiceConfiguration",
						HashMapDictionaryBuilder.<String, Object>put(
							"propagateChanges", true
						).build())) {

			FragmentEntry draftFragmentEntry =
				_fragmentEntryLocalService.getDraft(fragmentEntry);

			draftFragmentEntry.setHtml(
				"<div>" + RandomTestUtil.randomString() + "</div>");

			draftFragmentEntry = _fragmentEntryLocalService.updateDraft(
				draftFragmentEntry);

			_fragmentEntryLocalService.publishDraft(draftFragmentEntry);

			_assertPurge(false, false, layout);

			ContentLayoutTestUtil.publishLayout(draftLayout, layout);

			_assertPurge(false, true, layout);

			draftFragmentEntry = _fragmentEntryLocalService.getDraft(
				fragmentEntry);

			draftFragmentEntry.setHtml(
				"<div>" + RandomTestUtil.randomString() + "</div>");

			draftFragmentEntry = _fragmentEntryLocalService.updateDraft(
				draftFragmentEntry);

			Assert.assertNull(_bodies.poll(2, TimeUnit.SECONDS));

			_fragmentEntryLocalService.publishDraft(draftFragmentEntry);

			_assertPurge(false, true, layout);
		}
	}

	@Test
	@TestInfo({"LPD-120667", "LPD-120925"})
	public void testPurgeOnLayoutDelete() throws Exception {
		Group group = GroupTestUtil.addGroup();

		String groupCacheTag = "group" + group.getGroupId();

		Layout contentLayout = LayoutTestUtil.addTypeContentPublishedLayout(
			group, RandomTestUtil.randomString(),
			WorkflowConstants.STATUS_APPROVED);

		_pollBodies();

		_layoutLocalService.deleteLayout(contentLayout);

		_assertPurge(false, "layout" + contentLayout.getPlid(), groupCacheTag);

		Layout layout = LayoutTestUtil.addTypePortletLayout(group);

		_assertPurge(true, groupCacheTag);

		_pollBodies();

		_layoutLocalService.deleteLayout(layout);

		_assertPurge(false, "layout" + layout.getPlid(), groupCacheTag);
	}

	@Test
	@TestInfo("LPD-115753")
	public void testPurgeOnLayoutSetUpdate() throws Exception {
		Group group = GroupTestUtil.addGroup();

		_pollBodies();

		_layoutSetLocalService.updateSettings(
			group.getGroupId(), true, _getSettings());

		Assert.assertNull(_bodies.poll(2, TimeUnit.SECONDS));

		String settings = _getSettings();

		_layoutSetLocalService.updateSettings(
			group.getGroupId(), false, settings);

		_assertPurge(true, "group" + group.getGroupId());

		_layoutSetLocalService.updateSettings(
			group.getGroupId(), false, settings);

		Assert.assertNull(_bodies.poll(2, TimeUnit.SECONDS));
	}

	@Test
	@TestInfo("LPD-118900")
	public void testPurgeOnLayoutUpdate() throws Exception {
		Group group = GroupTestUtil.addGroup();

		Layout contentLayout = LayoutTestUtil.addTypeContentLayout(group);

		_testPurgeOnLayoutUpdate(contentLayout, false);

		ContentLayoutTestUtil.publishLayout(
			contentLayout.fetchDraftLayout(), contentLayout);

		_assertPurge(
			true, "layout" + contentLayout.getPlid(),
			"group" + group.getGroupId());

		_testPurgeOnLayoutUpdate(contentLayout, true);

		Layout privateContentLayout = LayoutTestUtil.addTypeContentLayout(
			group, true, false);

		_testPurgeOnLayoutUpdate(privateContentLayout, false);

		ContentLayoutTestUtil.publishLayout(
			privateContentLayout.fetchDraftLayout(), privateContentLayout);

		_testPurgeOnLayoutUpdate(privateContentLayout, false);

		_testPurgeOnLayoutUpdate(
			LayoutTestUtil.addTypePortletLayout(group), true);
		_testPurgeOnLayoutUpdate(
			LayoutTestUtil.addTypePortletLayout(group, true), false);

		LayoutPageTemplateEntry basicLayoutPageTemplateEntry =
			LayoutPageTemplateTestUtil.addLayoutPageTemplateEntry(
				group.getGroupId(), LayoutPageTemplateEntryTypeConstants.BASIC,
				WorkflowConstants.STATUS_APPROVED);

		_testPurgeOnLayoutUpdate(
			_layoutLocalService.getLayout(
				basicLayoutPageTemplateEntry.getPlid()),
			false);

		LayoutPageTemplateEntry displayPageLayoutPageTemplateEntry =
			LayoutPageTemplateTestUtil.addLayoutPageTemplateEntry(
				group.getGroupId(),
				LayoutPageTemplateEntryTypeConstants.DISPLAY_PAGE,
				WorkflowConstants.STATUS_APPROVED);

		_testPurgeOnLayoutUpdate(
			_layoutLocalService.getLayout(
				displayPageLayoutPageTemplateEntry.getPlid()),
			true);

		LayoutPageTemplateEntry masterLayoutPageTemplateEntry =
			LayoutPageTemplateTestUtil.addLayoutPageTemplateEntry(
				group.getGroupId(),
				LayoutPageTemplateEntryTypeConstants.MASTER_LAYOUT,
				WorkflowConstants.STATUS_APPROVED);

		_testPurgeOnLayoutUpdate(
			_layoutLocalService.getLayout(
				masterLayoutPageTemplateEntry.getPlid()),
			true);

		LayoutPageTemplateEntry widgetPageLayoutPageTemplateEntry =
			LayoutPageTemplateTestUtil.addLayoutPageTemplateEntry(
				group.getGroupId(),
				LayoutPageTemplateEntryTypeConstants.WIDGET_PAGE,
				WorkflowConstants.STATUS_APPROVED);

		_testPurgeOnLayoutUpdate(
			_layoutLocalService.getLayout(
				widgetPageLayoutPageTemplateEntry.getPlid()),
			false);

		LayoutUtilityPageEntry layoutUtilityPageEntry =
			_layoutUtilityPageEntryLocalService.addLayoutUtilityPageEntry(
				null, TestPropsValues.getUserId(), group.getGroupId(), 0, 0,
				true, RandomTestUtil.randomString(),
				LayoutUtilityPageEntryConstants.TYPE_SC_INTERNAL_SERVER_ERROR,
				null, ServiceContextTestUtil.getServiceContext());

		_testPurgeOnLayoutUpdate(
			_layoutLocalService.getLayout(layoutUtilityPageEntry.getPlid()),
			true);
	}

	@Test
	@TestInfo("LPD-115753")
	public void testPurgeOnSiteNavigationMenuUpdate() throws Exception {
		Group group = GroupTestUtil.addGroup();

		ServiceContext serviceContext =
			ServiceContextTestUtil.getServiceContext(
				group.getGroupId(), TestPropsValues.getUserId());

		SiteNavigationMenu siteNavigationMenu =
			_siteNavigationMenuLocalService.addSiteNavigationMenu(
				null, TestPropsValues.getUserId(), group.getGroupId(),
				RandomTestUtil.randomString(),
				SiteNavigationConstants.TYPE_DEFAULT, serviceContext);

		Assert.assertNull(_bodies.poll(2, TimeUnit.SECONDS));

		_siteNavigationMenuItemLocalService.addSiteNavigationMenuItem(
			null, TestPropsValues.getUserId(), group.getGroupId(),
			siteNavigationMenu.getSiteNavigationMenuId(), 0, "url",
			"url=https://" + RandomTestUtil.randomString() + ".com",
			serviceContext);

		_assertPurge(true, "group" + group.getGroupId());

		_siteNavigationMenuLocalService.deleteSiteNavigationMenu(
			siteNavigationMenu);

		_assertPurge(true, "group" + group.getGroupId());
	}

	@Test
	@TestInfo("LPD-115753")
	public void testPurgeOnStyleBookEntryUpdate() throws Exception {
		Group group = GroupTestUtil.addGroup();

		StyleBookEntry styleBookEntry1 = _addStyleBookEntry(
			group, RandomTestUtil.randomString());

		Assert.assertNull(_bodies.poll(2, TimeUnit.SECONDS));

		_styleBookEntryLocalService.updateDefaultStyleBookEntry(
			styleBookEntry1.getStyleBookEntryId(), true);

		Assert.assertNull(_bodies.poll(2, TimeUnit.SECONDS));

		StyleBookEntry styleBookEntry2 = _addStyleBookEntry(
			group, StringPool.BLANK);

		Layout layout = LayoutTestUtil.addTypeContentPublishedLayout(
			group, RandomTestUtil.randomString(),
			WorkflowConstants.STATUS_APPROVED);

		layout.setStyleBookEntryERC(styleBookEntry2.getExternalReferenceCode());

		layout = _layoutLocalService.updateLayout(layout);

		_pollBodies();

		_styleBookEntryLocalService.updateDefaultStyleBookEntry(
			styleBookEntry2.getStyleBookEntryId(), true);

		_assertPurge(
			true, "group" + group.getGroupId(), "layout" + layout.getPlid());

		StyleBookEntry styleBookEntry3 = _addStyleBookEntry(
			group, StringPool.BLANK);

		layout.setStyleBookEntryERC(styleBookEntry3.getExternalReferenceCode());

		layout = _layoutLocalService.updateLayout(layout);

		_pollBodies();

		_styleBookEntryLocalService.deleteStyleBookEntry(styleBookEntry3);

		_assertPurge(true, "layout" + layout.getPlid());
	}

	@Test
	@TestInfo("LPD-115753")
	public void testPurgeOnVirtualHostUpdate() throws Throwable {
		Group group1 = GroupTestUtil.addGroup();
		Group group2 = GroupTestUtil.addGroup();

		_pollBodies();

		String hostname = StringUtil.toLowerCase(
			RandomTestUtil.randomString() + ".com");

		_updateVirtualHosts(group1, hostname, StringPool.BLANK, false);

		_assertPurge(true, "group" + group1.getGroupId());

		_updateVirtualHosts(group1, hostname, StringPool.BLANK, false);

		Assert.assertNull(_bodies.poll(2, TimeUnit.SECONDS));

		_updateVirtualHosts(
			group1, hostname,
			LocaleUtil.toLanguageId(LocaleUtil.getSiteDefault()), false);

		_assertPurge(true, "group" + group1.getGroupId());

		TransactionInvokerUtil.invoke(
			_transactionConfig,
			() -> {
				_updateVirtualHosts(group1, null, null, false);
				_updateVirtualHosts(group2, hostname, StringPool.BLANK, false);

				return null;
			});

		_assertPurge(
			true, "group" + group1.getGroupId(), "group" + group2.getGroupId());

		_updateVirtualHosts(group2, null, null, false);

		_assertPurge(true, "group" + group2.getGroupId());

		_updateVirtualHosts(group1, hostname, StringPool.BLANK, true);

		Assert.assertNull(_bodies.poll(2, TimeUnit.SECONDS));

		VirtualHost virtualHost = _virtualHostLocalService.createVirtualHost(
			_counterLocalService.increment());

		virtualHost.setCompanyId(TestPropsValues.getCompanyId());
		virtualHost.setHostname(
			StringUtil.toLowerCase(RandomTestUtil.randomString() + ".com"));

		virtualHost = _virtualHostLocalService.addVirtualHost(virtualHost);

		_assertPurge(true, "company" + TestPropsValues.getCompanyId());

		_virtualHostLocalService.deleteVirtualHost(virtualHost);

		_assertPurge(true, "company" + TestPropsValues.getCompanyId());
	}

	private void _addFragmentEntryLinkToLayout(
			FragmentEntry fragmentEntry, Layout layout)
		throws Exception {

		ContentLayoutTestUtil.addFragmentEntryLinkToLayout(
			StringPool.BLANK, fragmentEntry.getCss(),
			fragmentEntry.getConfiguration(),
			fragmentEntry.getExternalReferenceCode(), null,
			fragmentEntry.getHtml(), fragmentEntry.getJs(), layout,
			fragmentEntry.getFragmentEntryKey(),
			_segmentsExperienceLocalService.fetchDefaultSegmentsExperienceId(
				layout.getPlid()),
			fragmentEntry.getType());
	}

	private StyleBookEntry _addStyleBookEntry(Group group, String themeId)
		throws Exception {

		return _styleBookEntryLocalService.addStyleBookEntry(
			null, TestPropsValues.getUserId(), group.getGroupId(), false,
			StringPool.BLANK, StringPool.BLANK, RandomTestUtil.randomString(),
			StringPool.BLANK, themeId,
			ServiceContextTestUtil.getServiceContext(
				group.getGroupId(), TestPropsValues.getUserId()));
	}

	private void _assertPurge(
			boolean expectGroupTag, boolean expectPurge, Layout layout)
		throws Exception {

		String body = _bodies.poll(2, TimeUnit.SECONDS);

		if (!expectPurge) {
			Assert.assertNull(body);

			return;
		}

		JSONObject jsonObject = JSONFactoryUtil.createJSONObject(body);

		Assert.assertTrue(jsonObject.getBoolean("soft"));

		JSONArray jsonArray = jsonObject.getJSONArray("tags");

		Assert.assertEquals(
			_NAMESPACE + "layout" + layout.getPlid(), jsonArray.getString(0));

		if (!expectGroupTag || layout.isPrivateLayout() || layout.isSystem()) {
			Assert.assertEquals(1, jsonArray.length());

			return;
		}

		Assert.assertEquals(
			_NAMESPACE + "group" + layout.getGroupId(), jsonArray.getString(1));
		Assert.assertEquals(2, jsonArray.length());
	}

	private void _assertPurge(boolean soft, String... cacheTags)
		throws Exception {

		String body = _bodies.poll(30, TimeUnit.SECONDS);

		Assert.assertNotNull(body);

		JSONObject jsonObject = JSONFactoryUtil.createJSONObject(body);

		Assert.assertEquals(soft, jsonObject.getBoolean("soft"));

		Set<String> expectedCacheTags = new HashSet<>();

		for (String cacheTag : cacheTags) {
			expectedCacheTags.add(_NAMESPACE + cacheTag);
		}

		Assert.assertEquals(
			expectedCacheTags,
			SetUtil.fromList(
				JSONUtil.toStringList(jsonObject.getJSONArray("tags"))));
	}

	private CompanyConfigurationTemporarySwapper
			_getCDNCompanyConfigurationTemporarySwapper()
		throws Exception {

		InetSocketAddress inetSocketAddress = _httpServer.getAddress();

		return new CompanyConfigurationTemporarySwapper(
			TestPropsValues.getCompanyId(),
			"com.liferay.cdn.configuration.CDNConfiguration",
			HashMapDictionaryBuilder.<String, Object>put(
				"coalesceWindow", 100L
			).put(
				"enabled", true
			).put(
				"endpoint",
				StringBundler.concat(
					"http://127.0.0.1:", inetSocketAddress.getPort(), "/purge")
			).put(
				"namespace", _NAMESPACE
			).put(
				"providerKey", "webhook"
			).build());
	}

	private String _getSettings() {
		return StringBundler.concat(
			RandomTestUtil.randomString(), StringPool.EQUAL,
			RandomTestUtil.randomString());
	}

	private void _pollBodies() throws Exception {
		while (_bodies.poll(500, TimeUnit.MILLISECONDS) != null);
	}

	private void _testPurgeOnLayoutUpdate(Layout layout, boolean expectPurge)
		throws Exception {

		_pollBodies();

		layout = _layoutLocalService.updateName(
			_layoutLocalService.getLayout(layout.getPlid()),
			RandomTestUtil.randomString(),
			LocaleUtil.toLanguageId(LocaleUtil.getSiteDefault()));

		_assertPurge(true, expectPurge, layout);

		layout.setThemeId(RandomTestUtil.randomString());

		layout = _layoutLocalService.updateLayout(layout);

		_assertPurge(false, expectPurge, layout);

		LayoutPageTemplateEntry layoutPageTemplateEntry =
			_layoutPageTemplateEntryLocalService.
				fetchLayoutPageTemplateEntryByPlid(layout.getPlid());

		if (layout.isTypeAssetDisplay() || layout.isTypeUtility() ||
			(layoutPageTemplateEntry != null)) {

			return;
		}

		layout.setHidden(true);

		layout = _layoutLocalService.updateLayout(layout);

		_assertPurge(true, expectPurge, layout);

		layout.setHidden(false);

		layout = _layoutLocalService.updateLayout(layout);

		_assertPurge(true, expectPurge, layout);

		Layout parentLayout = LayoutTestUtil.addTypePortletLayout(
			layout.getGroup());

		_pollBodies();

		_layoutLocalService.updateParentLayoutId(
			layout.getPlid(), parentLayout.getPlid());

		_assertPurge(true, expectPurge, layout);
	}

	private void _updateVirtualHosts(
			Group group, String hostname, String languageId,
			boolean privateLayout)
		throws Exception {

		TreeMap<String, String> virtualHostnames = new TreeMap<>();

		if (hostname != null) {
			virtualHostnames.put(hostname, languageId);
		}

		_layoutSetLocalService.updateVirtualHosts(
			group.getGroupId(), privateLayout, virtualHostnames);
	}

	private static final String _NAMESPACE = RandomTestUtil.randomString();

	private static final TransactionConfig _transactionConfig =
		TransactionConfig.Factory.create(
			Propagation.REQUIRED, new Class<?>[] {Exception.class});

	private final BlockingQueue<String> _bodies = new LinkedBlockingQueue<>();

	@Inject
	private CDNPurgeManager _cdnPurgeManager;

	private CompanyConfigurationTemporarySwapper
		_companyConfigurationTemporarySwapper;

	@Inject
	private CounterLocalService _counterLocalService;

	@Inject
	private FragmentEntryLocalService _fragmentEntryLocalService;

	private HttpServer _httpServer;

	@Inject
	private LayoutLocalService _layoutLocalService;

	@Inject
	private LayoutPageTemplateEntryLocalService
		_layoutPageTemplateEntryLocalService;

	@Inject
	private LayoutSetLocalService _layoutSetLocalService;

	@Inject
	private LayoutUtilityPageEntryLocalService
		_layoutUtilityPageEntryLocalService;

	@Inject
	private SegmentsExperienceLocalService _segmentsExperienceLocalService;

	@Inject
	private SiteNavigationMenuItemLocalService
		_siteNavigationMenuItemLocalService;

	@Inject
	private SiteNavigationMenuLocalService _siteNavigationMenuLocalService;

	@Inject
	private StyleBookEntryLocalService _styleBookEntryLocalService;

	@Inject
	private VirtualHostLocalService _virtualHostLocalService;

}