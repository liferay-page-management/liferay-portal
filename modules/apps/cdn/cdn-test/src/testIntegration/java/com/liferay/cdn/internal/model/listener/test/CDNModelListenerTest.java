/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.cdn.internal.model.listener.test;

import com.liferay.arquillian.extension.junit.bridge.junit.Arquillian;
import com.liferay.counter.kernel.service.CounterLocalService;
import com.liferay.fragment.constants.FragmentConstants;
import com.liferay.fragment.model.FragmentEntry;
import com.liferay.fragment.service.FragmentEntryLocalService;
import com.liferay.layout.test.util.ContentLayoutTestUtil;
import com.liferay.layout.test.util.LayoutTestUtil;
import com.liferay.petra.io.StreamUtil;
import com.liferay.petra.string.StringBundler;
import com.liferay.petra.string.StringPool;
import com.liferay.portal.configuration.test.util.CompanyConfigurationTemporarySwapper;
import com.liferay.portal.kernel.json.JSONFactoryUtil;
import com.liferay.portal.kernel.json.JSONObject;
import com.liferay.portal.kernel.json.JSONUtil;
import com.liferay.portal.kernel.model.Group;
import com.liferay.portal.kernel.model.Layout;
import com.liferay.portal.kernel.model.VirtualHost;
import com.liferay.portal.kernel.service.LayoutLocalService;
import com.liferay.portal.kernel.service.LayoutSetLocalService;
import com.liferay.portal.kernel.service.ServiceContext;
import com.liferay.portal.kernel.service.ServiceContextThreadLocal;
import com.liferay.portal.kernel.service.VirtualHostLocalService;
import com.liferay.portal.kernel.test.TestInfo;
import com.liferay.portal.kernel.test.rule.AggregateTestRule;
import com.liferay.portal.kernel.test.rule.DeleteAfterTestRun;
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
@RunWith(Arquillian.class)
public class CDNModelListenerTest {

	@ClassRule
	@Rule
	public static final AggregateTestRule aggregateTestRule =
		new AggregateTestRule(
			new LiferayIntegrationTestRule(),
			PermissionCheckerMethodTestRule.INSTANCE);

	@Before
	public void setUp() throws Exception {
		_group = GroupTestUtil.addGroup();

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

		_serviceContext = ServiceContextTestUtil.getServiceContext(
			_group.getGroupId(), TestPropsValues.getUserId());

		ServiceContextThreadLocal.pushServiceContext(_serviceContext);
	}

	@After
	public void tearDown() throws Exception {
		_httpServer.stop(0);

		ServiceContextThreadLocal.popServiceContext();
	}

	@FeatureFlag("LPD-107638")
	@Test
	@TestInfo("LPD-115753")
	public void testFragmentEntryLinkModelListener() throws Exception {
		FragmentEntry fragmentEntry =
			_fragmentEntryLocalService.addFragmentEntry(
				null, TestPropsValues.getUserId(), _group.getGroupId(), 0,
				RandomTestUtil.randomString(), RandomTestUtil.randomString(),
				StringPool.BLANK,
				"<div>" + RandomTestUtil.randomString() + "</div>",
				StringPool.BLANK, false, "{fieldSets: []}", null, 0, false,
				false, FragmentConstants.TYPE_COMPONENT, null,
				WorkflowConstants.STATUS_APPROVED, _serviceContext);

		Layout layout = LayoutTestUtil.addTypeContentPublishedLayout(
			_group, RandomTestUtil.randomString(),
			WorkflowConstants.STATUS_APPROVED);

		ContentLayoutTestUtil.addFragmentEntryLinkToLayout(
			StringPool.BLANK, fragmentEntry.getCss(),
			fragmentEntry.getConfiguration(),
			fragmentEntry.getExternalReferenceCode(), null,
			fragmentEntry.getHtml(), fragmentEntry.getJs(), layout,
			fragmentEntry.getFragmentEntryKey(),
			_segmentsExperienceLocalService.fetchDefaultSegmentsExperienceId(
				layout.getPlid()),
			fragmentEntry.getType());

		try (CompanyConfigurationTemporarySwapper
				cdnCompanyConfigurationTemporarySwapper =
					_getCDNCompanyConfigurationTemporarySwapper();
			CompanyConfigurationTemporarySwapper
				fragmentServiceCompanyConfigurationTemporarySwapper =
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

			_assertNoPurge();

			_fragmentEntryLocalService.publishDraft(draftFragmentEntry);

			_assertPurge("lfr-p" + layout.getPlid());
		}
	}

	@FeatureFlag("LPD-107638")
	@Test
	@TestInfo("LPD-115753")
	public void testLayoutModelListener() throws Throwable {
		Layout layout = LayoutTestUtil.addTypeContentPublishedLayout(
			_group, RandomTestUtil.randomString(),
			WorkflowConstants.STATUS_APPROVED);

		Layout draftLayout = layout.fetchDraftLayout();

		try (CompanyConfigurationTemporarySwapper
				cdnCompanyConfigurationTemporarySwapper =
					_getCDNCompanyConfigurationTemporarySwapper()) {

			ContentLayoutTestUtil.addFragmentEntryLinkToLayout(
				StringPool.BLANK, StringPool.BLANK, StringPool.BLANK, null,
				null, "<div>" + RandomTestUtil.randomString() + "</div>",
				StringPool.BLANK, draftLayout, StringPool.BLANK,
				_segmentsExperienceLocalService.
					fetchDefaultSegmentsExperienceId(draftLayout.getPlid()),
				FragmentConstants.TYPE_COMPONENT);

			draftLayout = _layoutLocalService.getLayout(draftLayout.getPlid());

			draftLayout.setStatus(WorkflowConstants.STATUS_DRAFT);

			Layout updatedDraftLayout = _layoutLocalService.updateLayout(
				draftLayout);

			_assertNoPurge();

			TransactionInvokerUtil.invoke(
				_transactionConfig,
				() -> {
					ContentLayoutTestUtil.publishLayout(
						updatedDraftLayout, layout);

					Assert.assertNull(_bodies.poll(1, TimeUnit.SECONDS));

					return null;
				});

			_assertPurge("lfr-p" + layout.getPlid());
		}
	}

	@FeatureFlag("LPD-107638")
	@Test
	@TestInfo("LPD-115753")
	public void testLayoutModelListenerWithPageTreeChanges() throws Exception {
		try (CompanyConfigurationTemporarySwapper
				cdnCompanyConfigurationTemporarySwapper =
					_getCDNCompanyConfigurationTemporarySwapper()) {

			Layout layout = LayoutTestUtil.addTypePortletLayout(_group);

			_assertPurge("lfr-s" + _group.getGroupId());

			String[] cacheTags = {
				"lfr-p" + layout.getPlid(), "lfr-s" + _group.getGroupId()
			};

			layout = _layoutLocalService.updateName(
				layout, RandomTestUtil.randomString(),
				LocaleUtil.toLanguageId(LocaleUtil.getSiteDefault()));

			_assertPurge(cacheTags);

			layout.setTitle(RandomTestUtil.randomString());

			layout = _layoutLocalService.updateLayout(layout);

			_assertPurge("lfr-p" + layout.getPlid());

			layout.setHidden(true);

			layout = _layoutLocalService.updateLayout(layout);

			_assertPurge(cacheTags);

			layout.setHidden(false);

			layout = _layoutLocalService.updateLayout(layout);

			_assertPurge(cacheTags);

			Layout parentLayout = LayoutTestUtil.addTypePortletLayout(_group);

			_assertPurge("lfr-s" + _group.getGroupId());

			layout = _layoutLocalService.updateParentLayoutId(
				layout.getPlid(), parentLayout.getPlid());

			_assertPurge(cacheTags);

			_layoutLocalService.deleteLayout(layout);

			_assertPurge(cacheTags);

			LayoutTestUtil.addTypePortletLayout(_group, true);

			_assertNoPurge();
		}
	}

	@FeatureFlag("LPD-107638")
	@Test
	@TestInfo("LPD-115753")
	public void testLayoutSetModelListener() throws Exception {
		try (CompanyConfigurationTemporarySwapper
				cdnCompanyConfigurationTemporarySwapper =
					_getCDNCompanyConfigurationTemporarySwapper()) {

			_layoutSetLocalService.updateSettings(
				_group.getGroupId(), true, _getSettings());

			_assertNoPurge();

			String settings = _getSettings();

			_layoutSetLocalService.updateSettings(
				_group.getGroupId(), false, settings);

			_assertPurge("lfr-s" + _group.getGroupId());

			_layoutSetLocalService.updateSettings(
				_group.getGroupId(), false, settings);

			_assertNoPurge();
		}
	}

	@FeatureFlag("LPD-107638")
	@Test
	@TestInfo("LPD-115753")
	public void testSiteNavigationMenuItemModelListener() throws Exception {
		SiteNavigationMenu siteNavigationMenu =
			_siteNavigationMenuLocalService.addSiteNavigationMenu(
				null, TestPropsValues.getUserId(), _group.getGroupId(),
				RandomTestUtil.randomString(),
				SiteNavigationConstants.TYPE_DEFAULT, _serviceContext);

		try (CompanyConfigurationTemporarySwapper
				cdnCompanyConfigurationTemporarySwapper =
					_getCDNCompanyConfigurationTemporarySwapper()) {

			_siteNavigationMenuItemLocalService.addSiteNavigationMenuItem(
				null, TestPropsValues.getUserId(), _group.getGroupId(),
				siteNavigationMenu.getSiteNavigationMenuId(), 0, "url",
				"url=https://" + RandomTestUtil.randomString() + ".com",
				_serviceContext);

			_assertPurge("lfr-s" + _group.getGroupId());

			_siteNavigationMenuLocalService.deleteSiteNavigationMenu(
				siteNavigationMenu);

			_assertPurge("lfr-s" + _group.getGroupId());
		}
	}

	@FeatureFlag("LPD-107638")
	@Test
	@TestInfo("LPD-115753")
	public void testStyleBookEntryModelListener() throws Exception {
		StyleBookEntry styleBookEntry =
			_styleBookEntryLocalService.addStyleBookEntry(
				null, TestPropsValues.getUserId(), _group.getGroupId(), false,
				StringPool.BLANK, StringPool.BLANK,
				RandomTestUtil.randomString(), StringPool.BLANK,
				RandomTestUtil.randomString(), _serviceContext);

		try (CompanyConfigurationTemporarySwapper
				cdnCompanyConfigurationTemporarySwapper =
					_getCDNCompanyConfigurationTemporarySwapper()) {

			_styleBookEntryLocalService.deleteStyleBookEntry(styleBookEntry);

			_assertPurge("lfr-s" + _group.getGroupId());
		}
	}

	@FeatureFlag("LPD-107638")
	@Test
	@TestInfo("LPD-115753")
	public void testVirtualHostModelListener() throws Throwable {
		_otherGroup = GroupTestUtil.addGroup();

		String hostname = StringUtil.toLowerCase(
			RandomTestUtil.randomString() + ".com");

		try (CompanyConfigurationTemporarySwapper
				cdnCompanyConfigurationTemporarySwapper =
					_getCDNCompanyConfigurationTemporarySwapper()) {

			_updateVirtualHosts(_group, hostname, StringPool.BLANK, false);

			_assertPurge("lfr-s" + _group.getGroupId());

			_updateVirtualHosts(_group, hostname, StringPool.BLANK, false);

			_assertNoPurge();

			_updateVirtualHosts(
				_group, hostname,
				LocaleUtil.toLanguageId(LocaleUtil.getSiteDefault()), false);

			_assertPurge("lfr-s" + _group.getGroupId());

			TransactionInvokerUtil.invoke(
				_transactionConfig,
				() -> {
					_updateVirtualHosts(_group, null, null, false);
					_updateVirtualHosts(
						_otherGroup, hostname, StringPool.BLANK, false);

					return null;
				});

			_assertPurge(
				"lfr-s" + _group.getGroupId(),
				"lfr-s" + _otherGroup.getGroupId());

			_updateVirtualHosts(_otherGroup, null, null, false);

			_assertPurge("lfr-s" + _otherGroup.getGroupId());

			_updateVirtualHosts(_group, hostname, StringPool.BLANK, true);

			_assertNoPurge();

			_updateVirtualHosts(_group, null, null, true);

			_assertNoPurge();

			VirtualHost virtualHost =
				_virtualHostLocalService.createVirtualHost(
					_counterLocalService.increment());

			virtualHost.setCompanyId(TestPropsValues.getCompanyId());
			virtualHost.setHostname(
				StringUtil.toLowerCase(RandomTestUtil.randomString() + ".com"));

			virtualHost = _virtualHostLocalService.addVirtualHost(virtualHost);

			_assertPurge("lfr-c" + TestPropsValues.getCompanyId());

			_virtualHostLocalService.deleteVirtualHost(virtualHost);

			_assertPurge("lfr-c" + TestPropsValues.getCompanyId());
		}
	}

	private void _assertNoPurge() throws Exception {
		Assert.assertNull(_bodies.poll(2, TimeUnit.SECONDS));
	}

	private void _assertPurge(String... cacheTags) throws Exception {
		String body = _bodies.poll(30, TimeUnit.SECONDS);

		Assert.assertNotNull(body);

		JSONObject jsonObject = JSONFactoryUtil.createJSONObject(body);

		Assert.assertEquals(
			SetUtil.fromArray(cacheTags),
			SetUtil.fromList(
				JSONUtil.toStringList(jsonObject.getJSONArray("tags"))));

		_assertNoPurge();
	}

	private CompanyConfigurationTemporarySwapper
			_getCDNCompanyConfigurationTemporarySwapper()
		throws Exception {

		InetSocketAddress inetSocketAddress = _httpServer.getAddress();

		return new CompanyConfigurationTemporarySwapper(
			TestPropsValues.getCompanyId(),
			"com.liferay.cdn.configuration.CDNConfiguration",
			HashMapDictionaryBuilder.<String, Object>put(
				"coalesceWindowMs", 100L
			).put(
				"enabled", true
			).put(
				"endpoint",
				StringBundler.concat(
					"http://127.0.0.1:", inetSocketAddress.getPort(), "/purge")
			).put(
				"providerKey", "custom"
			).build());
	}

	private String _getSettings() {
		return StringBundler.concat(
			RandomTestUtil.randomString(), StringPool.EQUAL,
			RandomTestUtil.randomString());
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

	private static final TransactionConfig _transactionConfig =
		TransactionConfig.Factory.create(
			Propagation.REQUIRED, new Class<?>[] {Exception.class});

	private final BlockingQueue<String> _bodies = new LinkedBlockingQueue<>();

	@Inject
	private CounterLocalService _counterLocalService;

	@Inject
	private FragmentEntryLocalService _fragmentEntryLocalService;

	@DeleteAfterTestRun
	private Group _group;

	private HttpServer _httpServer;

	@Inject
	private LayoutLocalService _layoutLocalService;

	@Inject
	private LayoutSetLocalService _layoutSetLocalService;

	@DeleteAfterTestRun
	private Group _otherGroup;

	@Inject
	private SegmentsExperienceLocalService _segmentsExperienceLocalService;

	private ServiceContext _serviceContext;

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