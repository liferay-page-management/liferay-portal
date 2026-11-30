/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.cdn.internal.model.listener.test;

import com.liferay.arquillian.extension.junit.bridge.junit.Arquillian;
import com.liferay.counter.kernel.service.CounterLocalService;
import com.liferay.exportimport.kernel.configuration.ExportImportConfigurationParameterMapFactoryUtil;
import com.liferay.exportimport.kernel.configuration.ExportImportConfigurationSettingsMapFactoryUtil;
import com.liferay.exportimport.kernel.configuration.constants.ExportImportConfigurationConstants;
import com.liferay.exportimport.kernel.model.ExportImportConfiguration;
import com.liferay.exportimport.kernel.service.ExportImportConfigurationLocalService;
import com.liferay.exportimport.kernel.service.ExportImportLocalService;
import com.liferay.exportimport.kernel.staging.StagingUtil;
import com.liferay.exportimport.test.util.ExportImportTestUtil;
import com.liferay.fragment.constants.FragmentConstants;
import com.liferay.fragment.model.FragmentEntry;
import com.liferay.fragment.service.FragmentEntryLocalService;
import com.liferay.journal.constants.JournalContentPortletKeys;
import com.liferay.journal.model.JournalArticle;
import com.liferay.launch.set.publisher.LaunchSetPublisher;
import com.liferay.layout.page.template.constants.LayoutPageTemplateEntryTypeConstants;
import com.liferay.layout.page.template.model.LayoutPageTemplateEntry;
import com.liferay.layout.page.template.service.LayoutPageTemplateEntryLocalService;
import com.liferay.layout.test.util.ContentLayoutTestUtil;
import com.liferay.layout.test.util.LayoutTestUtil;
import com.liferay.object.model.ObjectDefinition;
import com.liferay.object.model.ObjectEntry;
import com.liferay.object.service.ObjectDefinitionLocalService;
import com.liferay.object.service.ObjectEntryLocalService;
import com.liferay.petra.io.StreamUtil;
import com.liferay.petra.string.StringBundler;
import com.liferay.petra.string.StringPool;
import com.liferay.portal.configuration.test.util.CompanyConfigurationTemporarySwapper;
import com.liferay.portal.kernel.exception.ModelListenerException;
import com.liferay.portal.kernel.exception.PortalException;
import com.liferay.portal.kernel.json.JSONFactoryUtil;
import com.liferay.portal.kernel.json.JSONObject;
import com.liferay.portal.kernel.json.JSONUtil;
import com.liferay.portal.kernel.model.BaseModelListener;
import com.liferay.portal.kernel.model.Group;
import com.liferay.portal.kernel.model.Layout;
import com.liferay.portal.kernel.model.ModelListener;
import com.liferay.portal.kernel.model.PortletPreferences;
import com.liferay.portal.kernel.model.VirtualHost;
import com.liferay.portal.kernel.service.GroupLocalService;
import com.liferay.portal.kernel.service.LayoutLocalService;
import com.liferay.portal.kernel.service.LayoutSetLocalService;
import com.liferay.portal.kernel.service.ServiceContext;
import com.liferay.portal.kernel.service.ServiceContextThreadLocal;
import com.liferay.portal.kernel.service.VirtualHostLocalService;
import com.liferay.portal.kernel.test.rule.AggregateTestRule;
import com.liferay.portal.kernel.test.rule.DeleteAfterTestRun;
import com.liferay.portal.kernel.test.util.GroupTestUtil;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.kernel.test.util.ServiceContextTestUtil;
import com.liferay.portal.kernel.test.util.TestPropsValues;
import com.liferay.portal.kernel.transaction.Propagation;
import com.liferay.portal.kernel.transaction.TransactionConfig;
import com.liferay.portal.kernel.transaction.TransactionInvokerUtil;
import com.liferay.portal.kernel.util.HashMapBuilder;
import com.liferay.portal.kernel.util.HashMapDictionaryBuilder;
import com.liferay.portal.kernel.util.LocaleUtil;
import com.liferay.portal.kernel.util.MapUtil;
import com.liferay.portal.kernel.util.Portal;
import com.liferay.portal.kernel.util.SetUtil;
import com.liferay.portal.kernel.util.StringUtil;
import com.liferay.portal.kernel.util.TimeZoneUtil;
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

import java.io.File;
import java.io.InputStream;
import java.io.Serializable;

import java.net.InetSocketAddress;

import java.util.Map;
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

import org.osgi.framework.Bundle;
import org.osgi.framework.BundleContext;
import org.osgi.framework.FrameworkUtil;
import org.osgi.framework.ServiceRegistration;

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

		if (_launchSetObjectEntry != null) {
			_objectEntryLocalService.deleteObjectEntry(
				_launchSetObjectEntry.getObjectEntryId());
		}

		ServiceContextThreadLocal.popServiceContext();
	}

	@FeatureFlag("LPD-107638")
	@Test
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
	public void testLayoutModelListenerWithLaunchSetPublish() throws Throwable {
		Layout layout = LayoutTestUtil.addTypeContentPublishedLayout(
			_group, RandomTestUtil.randomString(),
			WorkflowConstants.STATUS_APPROVED);

		try (CompanyConfigurationTemporarySwapper
				cdnCompanyConfigurationTemporarySwapper =
					_getCDNCompanyConfigurationTemporarySwapper()) {

			_addLaunchSetObjectEntry(layout);

			_assertNoPurge();

			Assert.assertThrows(
				PortalException.class,
				() -> TransactionInvokerUtil.invoke(
					_transactionConfig,
					() -> {
						_launchSetPublisher.publish(
							_launchSetObjectEntry.getObjectEntryId());

						throw new PortalException();
					}));

			_assertNoPurge();

			TransactionInvokerUtil.invoke(
				_transactionConfig,
				() -> {
					_launchSetPublisher.publish(
						_launchSetObjectEntry.getObjectEntryId());

					Assert.assertNull(_bodies.poll(1, TimeUnit.SECONDS));

					return null;
				});

			_assertPurge("lfr-p" + layout.getPlid());
		}
	}

	@FeatureFlag("LPD-107638")
	@Test
	public void testLayoutModelListenerWithLayoutImport() throws Throwable {
		Layout layout = LayoutTestUtil.addTypePortletLayout(_group);

		File file = ExportImportTestUtil.exportLayoutsAsFile(_group, layout);

		layout.setTitle(RandomTestUtil.randomString());

		layout = _layoutLocalService.updateLayout(layout);

		ExportImportConfiguration exportImportConfiguration =
			_exportImportConfigurationLocalService.
				addDraftExportImportConfiguration(
					TestPropsValues.getUserId(),
					ExportImportConfigurationConstants.TYPE_IMPORT_LAYOUT,
					ExportImportConfigurationSettingsMapFactoryUtil.
						buildImportLayoutSettingsMap(
							TestPropsValues.getUserId(), _group.getGroupId(),
							false, null,
							ExportImportConfigurationParameterMapFactoryUtil.
								buildParameterMap(),
							LocaleUtil.US, TimeZoneUtil.GMT));

		try (CompanyConfigurationTemporarySwapper
				cdnCompanyConfigurationTemporarySwapper =
					_getCDNCompanyConfigurationTemporarySwapper()) {

			String message = RandomTestUtil.randomString();

			try {
				TransactionInvokerUtil.invoke(
					_transactionConfig,
					() -> {
						_exportImportLocalService.importLayouts(
							exportImportConfiguration, file);

						throw new Exception(message);
					});

				Assert.fail();
			}
			catch (Exception exception) {
				Assert.assertEquals(message, exception.getMessage());
			}

			_assertNoPurge();

			TransactionInvokerUtil.invoke(
				_transactionConfig,
				() -> {
					_exportImportLocalService.importLayouts(
						exportImportConfiguration, file);

					Assert.assertNull(_bodies.poll(1, TimeUnit.SECONDS));

					return null;
				});

			_assertPurge("lfr-p" + layout.getPlid());
		}
	}

	@FeatureFlag("LPD-107638")
	@Test
	public void testLayoutModelListenerWithLocalStaging() throws Exception {
		GroupTestUtil.enableLocalStaging(_group);

		_group = _groupLocalService.getGroup(_group.getGroupId());

		Group stagingGroup = _group.getStagingGroup();

		Layout stagingLayout = LayoutTestUtil.addTypePortletLayout(
			stagingGroup);

		LayoutTestUtil.addPortletToLayout(
			stagingLayout, JournalContentPortletKeys.JOURNAL_CONTENT);

		stagingLayout = _layoutLocalService.getLayout(stagingLayout.getPlid());

		StagingUtil.publishLayouts(
			TestPropsValues.getUserId(), stagingGroup.getGroupId(),
			_group.getGroupId(), false,
			ExportImportConfigurationParameterMapFactoryUtil.
				buildFullPublishParameterMap());

		Layout liveLayout = _layoutLocalService.getLayoutByUuidAndGroupId(
			stagingLayout.getUuid(), _group.getGroupId(), false);

		try (CompanyConfigurationTemporarySwapper
				cdnCompanyConfigurationTemporarySwapper =
					_getCDNCompanyConfigurationTemporarySwapper()) {

			stagingLayout.setTitle(RandomTestUtil.randomString());

			stagingLayout = _layoutLocalService.updateLayout(stagingLayout);

			LayoutTestUtil.addTypePortletLayout(stagingGroup);

			_assertNoPurge();

			ServiceRegistration<?> serviceRegistration = _registerModelListener(
				liveLayout.getPlid());

			try {
				StagingUtil.publishLayouts(
					TestPropsValues.getUserId(), stagingGroup.getGroupId(),
					_group.getGroupId(), false,
					new long[] {stagingLayout.getLayoutId()},
					ExportImportConfigurationParameterMapFactoryUtil.
						buildFullPublishParameterMap());
			}
			finally {
				serviceRegistration.unregister();
			}

			Layout failedLiveLayout = _layoutLocalService.getLayout(
				liveLayout.getPlid());

			Assert.assertEquals(
				liveLayout.getTitle(), failedLiveLayout.getTitle());

			_assertNoPurge();

			StagingUtil.publishLayouts(
				TestPropsValues.getUserId(), stagingGroup.getGroupId(),
				_group.getGroupId(), false,
				new long[] {stagingLayout.getLayoutId()},
				ExportImportConfigurationParameterMapFactoryUtil.
					buildFullPublishParameterMap());

			_assertPurge("lfr-p" + liveLayout.getPlid());
		}
	}

	@FeatureFlag("LPD-107638")
	@Test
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
	public void testLayoutPageTemplateEntryModelListener() throws Exception {
		LayoutPageTemplateEntry layoutPageTemplateEntry1 =
			_addLayoutPageTemplateEntry();
		LayoutPageTemplateEntry layoutPageTemplateEntry2 =
			_addLayoutPageTemplateEntry();

		try (CompanyConfigurationTemporarySwapper
				cdnCompanyConfigurationTemporarySwapper =
					_getCDNCompanyConfigurationTemporarySwapper()) {

			Layout layout = _layoutLocalService.getLayout(
				layoutPageTemplateEntry1.getPlid());

			layout.setTitle(RandomTestUtil.randomString());

			_layoutLocalService.updateLayout(layout);

			_assertPurge("lfr-p" + layoutPageTemplateEntry1.getPlid());

			_layoutPageTemplateEntryLocalService.updateLayoutPageTemplateEntry(
				layoutPageTemplateEntry1.getLayoutPageTemplateEntryId(), true);

			_assertNoPurge();

			_layoutPageTemplateEntryLocalService.updateLayoutPageTemplateEntry(
				layoutPageTemplateEntry2.getLayoutPageTemplateEntryId(), true);

			_assertPurge("lfr-p" + layoutPageTemplateEntry1.getPlid());

			_layoutPageTemplateEntryLocalService.deleteLayoutPageTemplateEntry(
				layoutPageTemplateEntry2.getLayoutPageTemplateEntryId());

			_assertPurge("lfr-p" + layoutPageTemplateEntry2.getPlid());
		}
	}

	@FeatureFlag("LPD-107638")
	@Test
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

	private ObjectEntry _addLaunchEntryObjectEntry(
			String baseVersionKey, String className, long classPK)
		throws Exception {

		ObjectEntry objectEntry = _addObjectEntry(
			"LaunchEntry",
			HashMapBuilder.<String, Serializable>put(
				"baseVersionKey", baseVersionKey
			).put(
				"className", className
			).put(
				"classPK", classPK
			).put(
				"r_launchSetToLaunchEntries_c_launchSetId",
				_launchSetObjectEntry.getObjectEntryId()
			).build());

		return _objectEntryLocalService.getObjectEntry(
			objectEntry.getObjectEntryId());
	}

	private void _addLaunchSetObjectEntry(Layout layout) throws Exception {
		_launchSetObjectEntry = _addObjectEntry(
			"LaunchSet",
			HashMapBuilder.<String, Serializable>put(
				"name", RandomTestUtil.randomString()
			).build());

		ObjectEntry launchEntryObjectEntry = _addLaunchEntryObjectEntry(
			String.valueOf(layout.getPlid()), Layout.class.getName(),
			layout.getPlid());

		Layout launchDraftLayout = _layoutLocalService.getLayout(
			MapUtil.getLong(launchEntryObjectEntry.getValues(), "draftId"));

		ContentLayoutTestUtil.addFragmentEntryLinkToLayout(
			StringPool.BLANK, StringPool.BLANK, StringPool.BLANK, null, null,
			"<div>" + RandomTestUtil.randomString() + "</div>",
			StringPool.BLANK, launchDraftLayout, StringPool.BLANK,
			_segmentsExperienceLocalService.fetchDefaultSegmentsExperienceId(
				launchDraftLayout.getPlid()),
			FragmentConstants.TYPE_COMPONENT);
	}

	private LayoutPageTemplateEntry _addLayoutPageTemplateEntry()
		throws Exception {

		return _layoutPageTemplateEntryLocalService.addLayoutPageTemplateEntry(
			null, TestPropsValues.getUserId(), _group.getGroupId(), 0, null,
			_portal.getClassNameId(JournalArticle.class.getName()),
			"BASIC-WEB-CONTENT", RandomTestUtil.randomString(),
			LayoutPageTemplateEntryTypeConstants.DISPLAY_PAGE, 0,
			WorkflowConstants.STATUS_APPROVED, _serviceContext);
	}

	private ObjectEntry _addObjectEntry(
			String objectDefinitionName, Map<String, Serializable> values)
		throws Exception {

		ObjectDefinition objectDefinition =
			_objectDefinitionLocalService.getObjectDefinition(
				TestPropsValues.getCompanyId(), objectDefinitionName);

		ServiceContext serviceContext = (ServiceContext)_serviceContext.clone();

		serviceContext.setWorkflowAction(WorkflowConstants.ACTION_SAVE_DRAFT);

		return _objectEntryLocalService.addObjectEntry(
			0, TestPropsValues.getUserId(),
			objectDefinition.getObjectDefinitionId(), 0,
			LocaleUtil.toLanguageId(LocaleUtil.getSiteDefault()), values,
			serviceContext);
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
				"templateKey", "custom"
			).build());
	}

	private String _getSettings() {
		return StringBundler.concat(
			RandomTestUtil.randomString(), StringPool.EQUAL,
			RandomTestUtil.randomString());
	}

	private ServiceRegistration<?> _registerModelListener(long plid) {
		Bundle bundle = FrameworkUtil.getBundle(CDNModelListenerTest.class);

		BundleContext bundleContext = bundle.getBundleContext();

		return bundleContext.registerService(
			ModelListener.class,
			new BaseModelListener<PortletPreferences>() {

				@Override
				public void onBeforeUpdate(
					PortletPreferences originalPortletPreferences,
					PortletPreferences portletPreferences) {

					if (portletPreferences.getPlid() == plid) {
						throw new ModelListenerException();
					}
				}

			},
			null);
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
	private ExportImportConfigurationLocalService
		_exportImportConfigurationLocalService;

	@Inject
	private ExportImportLocalService _exportImportLocalService;

	@Inject
	private FragmentEntryLocalService _fragmentEntryLocalService;

	@DeleteAfterTestRun
	private Group _group;

	@Inject
	private GroupLocalService _groupLocalService;

	private HttpServer _httpServer;
	private ObjectEntry _launchSetObjectEntry;

	@Inject
	private LaunchSetPublisher _launchSetPublisher;

	@Inject
	private LayoutLocalService _layoutLocalService;

	@Inject
	private LayoutPageTemplateEntryLocalService
		_layoutPageTemplateEntryLocalService;

	@Inject
	private LayoutSetLocalService _layoutSetLocalService;

	@Inject
	private ObjectDefinitionLocalService _objectDefinitionLocalService;

	@Inject
	private ObjectEntryLocalService _objectEntryLocalService;

	@DeleteAfterTestRun
	private Group _otherGroup;

	@Inject
	private Portal _portal;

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