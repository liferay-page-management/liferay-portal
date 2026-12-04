/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.layout.markdown.internal.servlet.filter.test;

import com.liferay.arquillian.extension.junit.bridge.junit.Arquillian;
import com.liferay.change.tracking.model.CTCollection;
import com.liferay.change.tracking.service.CTCollectionLocalService;
import com.liferay.fragment.constants.FragmentConstants;
import com.liferay.layout.constants.LayoutTypeSettingsConstants;
import com.liferay.layout.test.util.ContentLayoutTestUtil;
import com.liferay.layout.test.util.LayoutTestUtil;
import com.liferay.petra.lang.SafeCloseable;
import com.liferay.petra.string.StringBundler;
import com.liferay.petra.string.StringPool;
import com.liferay.portal.kernel.change.tracking.CTCollectionThreadLocal;
import com.liferay.portal.kernel.model.Group;
import com.liferay.portal.kernel.model.Layout;
import com.liferay.portal.kernel.model.ResourceConstants;
import com.liferay.portal.kernel.model.Role;
import com.liferay.portal.kernel.model.role.RoleConstants;
import com.liferay.portal.kernel.security.permission.ActionKeys;
import com.liferay.portal.kernel.service.LayoutLocalService;
import com.liferay.portal.kernel.service.ResourcePermissionLocalService;
import com.liferay.portal.kernel.service.RoleLocalService;
import com.liferay.portal.kernel.test.ReflectionTestUtil;
import com.liferay.portal.kernel.test.TestInfo;
import com.liferay.portal.kernel.test.rule.AggregateTestRule;
import com.liferay.portal.kernel.test.util.GroupTestUtil;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.kernel.test.util.TestPropsValues;
import com.liferay.portal.kernel.util.Portal;
import com.liferay.portal.kernel.util.UnicodeProperties;
import com.liferay.portal.test.rule.FeatureFlag;
import com.liferay.portal.test.rule.Inject;
import com.liferay.portal.test.rule.LiferayIntegrationTestRule;
import com.liferay.portal.test.rule.PermissionCheckerMethodTestRule;
import com.liferay.portal.util.PortalImpl;
import com.liferay.segments.service.SegmentsExperienceLocalService;

import jakarta.servlet.Filter;

import java.io.PrintWriter;

import org.junit.Assert;
import org.junit.Before;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;
import org.junit.runner.RunWith;

import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

/**
 * @author Balázs Sáfrány-Kovalik
 */
@RunWith(Arquillian.class)
public class LayoutMarkdownFilterTest {

	@ClassRule
	@Rule
	public static final AggregateTestRule aggregateTestRule =
		new AggregateTestRule(
			new LiferayIntegrationTestRule(),
			PermissionCheckerMethodTestRule.INSTANCE);

	@Before
	public void setUp() throws Exception {
		_group = GroupTestUtil.addGroup();
	}

	@FeatureFlag("LPD-100037")
	@Test
	@TestInfo("LPD-118941")
	public void testDoFilter() throws Exception {
		_testDoFilter();
		_testDoFilterWithDisabledMarkdown();
		_testDoFilterWithInvalidPathPrefix();
		_testDoFilterWithPathContext();
		_testDoFilterWithProxyPath();
		_testDoFilterWithPublication();
		_testDoFilterWithRepublishedLayout();
		_testDoFilterWithoutGuestViewPermission();
		_testDoFilterWithoutMarkdownSuffix();
	}

	@FeatureFlag(enable = false, value = "LPD-100037")
	@Test
	@TestInfo("LPD-118941")
	public void testDoFilterWithDisabledFeatureFlag() throws Exception {
		Layout layout = _addLayout(
			"<h1>" + RandomTestUtil.randomString() + "</h1>", true);

		Assert.assertEquals(
			_CHAIN_CONTENT, _getFilteredContent(_getRequestURI(layout)));
	}

	private String _addFragment(Layout layout) throws Exception {
		String text = RandomTestUtil.randomString();

		Layout draftLayout = layout.fetchDraftLayout();

		ContentLayoutTestUtil.addFragmentEntryLinkToLayout(
			StringPool.BLANK, StringPool.BLANK, StringPool.BLANK, null, null,
			"<p>" + text + "</p>", StringPool.BLANK, draftLayout, null,
			_segmentsExperienceLocalService.fetchDefaultSegmentsExperienceId(
				draftLayout.getPlid()),
			FragmentConstants.TYPE_COMPONENT);

		ContentLayoutTestUtil.publishLayout(draftLayout, layout);

		return text;
	}

	private Layout _addLayout(String html, boolean markdownEnabled)
		throws Exception {

		Layout layout = LayoutTestUtil.addTypeContentLayout(_group);

		Layout draftLayout = layout.fetchDraftLayout();

		ContentLayoutTestUtil.addFragmentEntryLinkToLayout(
			StringPool.BLANK, StringPool.BLANK, StringPool.BLANK, null, null,
			html, StringPool.BLANK, draftLayout, null,
			_segmentsExperienceLocalService.fetchDefaultSegmentsExperienceId(
				draftLayout.getPlid()),
			FragmentConstants.TYPE_COMPONENT);

		ContentLayoutTestUtil.publishLayout(draftLayout, layout);

		layout = _layoutLocalService.getLayout(layout.getPlid());

		if (!markdownEnabled) {
			return layout;
		}

		UnicodeProperties unicodeProperties =
			layout.getTypeSettingsProperties();

		unicodeProperties.put(
			LayoutTypeSettingsConstants.KEY_MARKDOWN_ENABLED,
			Boolean.TRUE.toString());

		return _layoutLocalService.updateTypeSettings(
			layout, unicodeProperties.toString());
	}

	private String _getFilteredContent(
			MockHttpServletRequest mockHttpServletRequest)
		throws Exception {

		MockHttpServletResponse mockHttpServletResponse =
			new MockHttpServletResponse();

		_filter.doFilter(
			mockHttpServletRequest, mockHttpServletResponse,
			(servletRequest, servletResponse) -> {
				PrintWriter printWriter = servletResponse.getWriter();

				printWriter.write(_CHAIN_CONTENT);
			});

		return mockHttpServletResponse.getContentAsString();
	}

	private String _getFilteredContent(String requestURI) throws Exception {
		return _getFilteredContent(
			new MockHttpServletRequest("GET", requestURI));
	}

	private String _getRequestURI(Layout layout) {
		return StringBundler.concat(
			"/web", _group.getFriendlyURL(), layout.getFriendlyURL(), ".md");
	}

	private void _testDoFilter() throws Exception {
		String heading = RandomTestUtil.randomString();
		String paragraph = RandomTestUtil.randomString();

		Layout layout = _addLayout(
			StringBundler.concat(
				"<h1>", heading, "</h1><p>", paragraph, "</p>"),
			true);

		String markdown = _getFilteredContent(_getRequestURI(layout));

		Assert.assertTrue(markdown.contains("# " + heading));
		Assert.assertFalse(markdown.contains("<h1>"));
		Assert.assertFalse(markdown.contains("<html"));
		Assert.assertTrue(markdown.contains(paragraph));
	}

	private void _testDoFilterWithDisabledMarkdown() throws Exception {
		Layout layout = _addLayout(
			"<h1>" + RandomTestUtil.randomString() + "</h1>", false);

		Assert.assertEquals(
			_CHAIN_CONTENT, _getFilteredContent(_getRequestURI(layout)));
	}

	private void _testDoFilterWithInvalidPathPrefix() throws Exception {
		Layout layout = _addLayout(
			"<h1>" + RandomTestUtil.randomString() + "</h1>", true);

		Assert.assertEquals(
			_CHAIN_CONTENT,
			_getFilteredContent(
				StringPool.SLASH + RandomTestUtil.randomString() +
					_getRequestURI(layout)));
	}

	private void _testDoFilterWithPathContext() throws Exception {
		String heading = RandomTestUtil.randomString();

		Layout layout = _addLayout("<h1>" + heading + "</h1>", true);

		String pathContext = StringPool.SLASH + RandomTestUtil.randomString();

		MockHttpServletRequest mockHttpServletRequest =
			new MockHttpServletRequest(
				"GET", pathContext + _getRequestURI(layout));

		mockHttpServletRequest.setContextPath(pathContext);

		Portal portal = ReflectionTestUtil.getFieldValue(_filter, "_portal");

		try {
			ReflectionTestUtil.setFieldValue(
				_filter, "_portal",
				new PortalImpl() {

					@Override
					public String getPathFriendlyURLPublic() {
						return pathContext + super.getPathFriendlyURLPublic();
					}

				});

			String markdown = _getFilteredContent(mockHttpServletRequest);

			Assert.assertTrue(markdown.contains("# " + heading));
		}
		finally {
			ReflectionTestUtil.setFieldValue(_filter, "_portal", portal);
		}
	}

	private void _testDoFilterWithProxyPath() throws Exception {
		String heading = RandomTestUtil.randomString();

		Layout layout = _addLayout("<h1>" + heading + "</h1>", true);

		String pathProxy = StringPool.SLASH + RandomTestUtil.randomString();

		Portal portal = ReflectionTestUtil.getFieldValue(_filter, "_portal");

		try {
			ReflectionTestUtil.setFieldValue(
				_filter, "_portal",
				new PortalImpl() {

					@Override
					public String getPathFriendlyURLPublic() {
						return pathProxy + super.getPathFriendlyURLPublic();
					}

					@Override
					public String getPathProxy() {
						return pathProxy;
					}

				});

			String markdown = _getFilteredContent(_getRequestURI(layout));

			Assert.assertTrue(markdown.contains("# " + heading));
		}
		finally {
			ReflectionTestUtil.setFieldValue(_filter, "_portal", portal);
		}
	}

	private void _testDoFilterWithPublication() throws Exception {
		String text = RandomTestUtil.randomString();

		Layout layout = _addLayout("<p>" + text + "</p>", true);

		CTCollection ctCollection = _ctCollectionLocalService.addCTCollection(
			null, TestPropsValues.getCompanyId(), TestPropsValues.getUserId(),
			0, RandomTestUtil.randomString(), null);

		String addedText = null;
		String markdown = null;

		try (SafeCloseable safeCloseable =
				CTCollectionThreadLocal.setCTCollectionIdWithSafeCloseable(
					ctCollection.getCtCollectionId())) {

			addedText = _addFragment(layout);

			markdown = _getFilteredContent(_getRequestURI(layout));
		}

		Assert.assertFalse(markdown.contains(addedText));
		Assert.assertTrue(markdown.contains(text));
	}

	private void _testDoFilterWithRepublishedLayout() throws Exception {
		String heading = RandomTestUtil.randomString();

		Layout layout = _addLayout("<h1>" + heading + "</h1>", true);

		String text = _addFragment(layout);

		String markdown = _getFilteredContent(_getRequestURI(layout));

		Assert.assertTrue(markdown.contains("# " + heading));
		Assert.assertTrue(markdown.contains(text));
	}

	private void _testDoFilterWithoutGuestViewPermission() throws Exception {
		Layout layout = _addLayout(
			"<h1>" + RandomTestUtil.randomString() + "</h1>", true);

		Role role = _roleLocalService.getRole(
			layout.getCompanyId(), RoleConstants.GUEST);

		_resourcePermissionLocalService.removeResourcePermission(
			layout.getCompanyId(), Layout.class.getName(),
			ResourceConstants.SCOPE_INDIVIDUAL,
			String.valueOf(layout.getPlid()), role.getRoleId(),
			ActionKeys.VIEW);

		Assert.assertEquals(
			_CHAIN_CONTENT, _getFilteredContent(_getRequestURI(layout)));
	}

	private void _testDoFilterWithoutMarkdownSuffix() throws Exception {
		Layout layout = _addLayout(
			"<h1>" + RandomTestUtil.randomString() + "</h1>", true);

		Assert.assertEquals(
			_CHAIN_CONTENT,
			_getFilteredContent(
				"/web" + _group.getFriendlyURL() + layout.getFriendlyURL()));
	}

	private static final String _CHAIN_CONTENT = "FILTER_CHAIN_WAS_INVOKED";

	@Inject
	private CTCollectionLocalService _ctCollectionLocalService;

	@Inject(filter = "servlet-filter-name=Layout Markdown Filter")
	private Filter _filter;

	private Group _group;

	@Inject
	private LayoutLocalService _layoutLocalService;

	@Inject
	private ResourcePermissionLocalService _resourcePermissionLocalService;

	@Inject
	private RoleLocalService _roleLocalService;

	@Inject
	private SegmentsExperienceLocalService _segmentsExperienceLocalService;

}