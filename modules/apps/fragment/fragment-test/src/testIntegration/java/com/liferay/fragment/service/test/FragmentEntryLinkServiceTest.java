/**
 * SPDX-FileCopyrightText: (c) 2000 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.fragment.service.test;

import com.liferay.arquillian.extension.junit.bridge.junit.Arquillian;
import com.liferay.depot.constants.DepotConstants;
import com.liferay.depot.model.DepotEntry;
import com.liferay.depot.service.DepotEntryGroupRelLocalService;
import com.liferay.depot.service.DepotEntryService;
import com.liferay.fragment.exception.NoSuchEntryException;
import com.liferay.fragment.model.FragmentCollection;
import com.liferay.fragment.model.FragmentEntry;
import com.liferay.fragment.model.FragmentEntryLink;
import com.liferay.fragment.service.FragmentCollectionLocalService;
import com.liferay.fragment.service.FragmentEntryLinkLocalService;
import com.liferay.fragment.service.FragmentEntryLinkService;
import com.liferay.fragment.test.util.FragmentEntryTestUtil;
import com.liferay.fragment.test.util.FragmentTestUtil;
import com.liferay.layout.test.util.LayoutTestUtil;
import com.liferay.petra.string.StringPool;
import com.liferay.portal.kernel.json.JSONUtil;
import com.liferay.portal.kernel.model.Group;
import com.liferay.portal.kernel.model.GroupConstants;
import com.liferay.portal.kernel.model.Layout;
import com.liferay.portal.kernel.model.ResourceConstants;
import com.liferay.portal.kernel.model.role.RoleConstants;
import com.liferay.portal.kernel.security.auth.PrincipalException;
import com.liferay.portal.kernel.security.permission.ActionKeys;
import com.liferay.portal.kernel.service.GroupLocalService;
import com.liferay.portal.kernel.service.ServiceContext;
import com.liferay.portal.kernel.test.context.ContextUserReplace;
import com.liferay.portal.kernel.test.rule.AggregateTestRule;
import com.liferay.portal.kernel.test.util.GroupTestUtil;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.kernel.test.util.RoleTestUtil;
import com.liferay.portal.kernel.test.util.ServiceContextTestUtil;
import com.liferay.portal.kernel.test.util.TestPropsValues;
import com.liferay.portal.kernel.test.util.UserTestUtil;
import com.liferay.portal.kernel.util.ScopeUtil;
import com.liferay.portal.test.rule.Inject;
import com.liferay.portal.test.rule.LiferayIntegrationTestRule;
import com.liferay.portal.test.rule.PermissionCheckerMethodTestRule;
import com.liferay.segments.service.SegmentsExperienceLocalService;

import org.junit.Assert;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;
import org.junit.runner.RunWith;

/**
 * @author Kyle Miho
 */
@RunWith(Arquillian.class)
public class FragmentEntryLinkServiceTest {

	@ClassRule
	@Rule
	public static final AggregateTestRule aggregateTestRule =
		new AggregateTestRule(
			new LiferayIntegrationTestRule(),
			PermissionCheckerMethodTestRule.INSTANCE);

	@Test
	public void testAddFragmentEntryLink() throws Exception {
		_testAddFragmentEntryLink();
		_testAddFragmentEntryLinkWithInvalidFragmentEntryERC();
		_testAddFragmentEntryLinkWithInvalidRendererKey();
		_testAddFragmentEntryLinkWithoutAddPermission();
		_testAddFragmentEntryLinkWithoutFragmentEntryGroupView();
	}

	@Test
	public void testDeleteFragmentEntryLink() throws Exception {
		_testDeleteFragmentEntryLink();
		_testDeleteFragmentEntryLinkByExternalReferenceCode();
		_testDeleteFragmentEntryLinkByExternalReferenceCodeWithoutDeletePermission();
	}

	@Test
	public void testGetFragmentEntryLinkByExternalReferenceCode()
		throws Exception {

		_testGetFragmentEntryLinkByExternalReferenceCode();
		_testGetFragmentEntryLinkByExternalReferenceCodeWithoutLayoutViewPermission();
		_testGetFragmentEntryLinkByExternalReferenceCodeWithoutViewPermission();
	}

	@Test
	public void testUpdateFragmentEntryLink() throws Exception {
		Group group = GroupTestUtil.addGroup();

		FragmentEntry fragmentEntry = _addFragmentEntry(group);
		Layout layout = LayoutTestUtil.addTypeContentLayout(group);

		FragmentEntryLink fragmentEntryLink =
			FragmentTestUtil.addFragmentEntryLink(
				fragmentEntry, layout.getPlid());

		String editableValues = String.valueOf(
			JSONUtil.put(
				RandomTestUtil.randomString(), RandomTestUtil.randomString()));

		FragmentEntryLink updatedFragmentEntryLink =
			_fragmentEntryLinkService.updateFragmentEntryLink(
				fragmentEntryLink.getFragmentEntryLinkId(), editableValues);

		Assert.assertEquals(
			editableValues, updatedFragmentEntryLink.getEditableValues());
	}

	private FragmentEntry _addFragmentEntry(Group group) throws Exception {
		FragmentCollection fragmentCollection =
			FragmentTestUtil.addFragmentCollection(group.getGroupId());

		return FragmentEntryTestUtil.addFragmentEntry(
			fragmentCollection.getFragmentCollectionId());
	}

	private FragmentEntryLink _addFragmentEntryLink(
			FragmentEntry fragmentEntry, Layout layout)
		throws Exception {

		return _fragmentEntryLinkService.addFragmentEntryLink(
			null, layout.getGroupId(), fragmentEntry.getExternalReferenceCode(),
			ScopeUtil.getItemScopeExternalReferenceCode(
				fragmentEntry.getGroupId(), layout.getGroupId()),
			_segmentsExperienceLocalService.fetchDefaultSegmentsExperienceId(
				layout.getPlid()),
			layout.getPlid(), StringPool.BLANK, null,
			ServiceContextTestUtil.getServiceContext(
				layout.getGroupId(), TestPropsValues.getUserId()));
	}

	private void _testAddFragmentEntryLink() throws Exception {
		Group group = GroupTestUtil.addGroup();

		FragmentEntry fragmentEntry = _addFragmentEntry(group);
		Layout layout = LayoutTestUtil.addTypeContentLayout(group);

		ServiceContext serviceContext =
			ServiceContextTestUtil.getServiceContext(
				group, TestPropsValues.getUserId());

		FragmentEntryLink fragmentEntryLink =
			_fragmentEntryLinkService.addFragmentEntryLink(
				null, group.getGroupId(),
				fragmentEntry.getExternalReferenceCode(), null,
				_segmentsExperienceLocalService.
					fetchDefaultSegmentsExperienceId(layout.getPlid()),
				layout.getPlid(), StringPool.BLANK, null, serviceContext);

		Assert.assertEquals(
			fragmentEntry.getConfiguration(),
			fragmentEntryLink.getConfiguration());
		Assert.assertEquals(fragmentEntry.getCss(), fragmentEntryLink.getCss());
		Assert.assertEquals(
			fragmentEntry.getHtml(), fragmentEntryLink.getHtml());
		Assert.assertEquals(fragmentEntry.getJs(), fragmentEntryLink.getJs());
	}

	private void _testAddFragmentEntryLinkWithInvalidFragmentEntryERC()
		throws Exception {

		Group group = GroupTestUtil.addGroup();

		Layout layout = LayoutTestUtil.addTypeContentLayout(group);

		Assert.assertThrows(
			NoSuchEntryException.class,
			() -> _fragmentEntryLinkService.addFragmentEntryLink(
				null, group.getGroupId(), RandomTestUtil.randomString(), null,
				_segmentsExperienceLocalService.
					fetchDefaultSegmentsExperienceId(layout.getPlid()),
				layout.getPlid(), StringPool.BLANK, null,
				ServiceContextTestUtil.getServiceContext(
					group, TestPropsValues.getUserId())));
	}

	private void _testAddFragmentEntryLinkWithInvalidRendererKey()
		throws Exception {

		Group group = GroupTestUtil.addGroup();

		Layout layout = LayoutTestUtil.addTypeContentLayout(group);

		Assert.assertThrows(
			NoSuchEntryException.class,
			() -> _fragmentEntryLinkService.addFragmentEntryLink(
				null, group.getGroupId(), null, null,
				_segmentsExperienceLocalService.
					fetchDefaultSegmentsExperienceId(layout.getPlid()),
				layout.getPlid(), StringPool.BLANK,
				RandomTestUtil.randomString(),
				ServiceContextTestUtil.getServiceContext(
					group, TestPropsValues.getUserId())));
	}

	private void _testAddFragmentEntryLinkWithoutAddPermission()
		throws Exception {

		Group group = GroupTestUtil.addGroup();

		FragmentEntry fragmentEntry = _addFragmentEntry(group);
		Layout layout = LayoutTestUtil.addTypeContentLayout(group);

		try (ContextUserReplace contextUserReplace = new ContextUserReplace(
				UserTestUtil.addGroupUser(group, RoleConstants.SITE_MEMBER))) {

			Assert.assertThrows(
				PrincipalException.class,
				() -> _fragmentEntryLinkService.addFragmentEntryLink(
					null, group.getGroupId(),
					fragmentEntry.getExternalReferenceCode(), null,
					_segmentsExperienceLocalService.
						fetchDefaultSegmentsExperienceId(layout.getPlid()),
					layout.getPlid(), StringPool.BLANK, null,
					ServiceContextTestUtil.getServiceContext(
						group, TestPropsValues.getUserId())));
		}
	}

	private void _testAddFragmentEntryLinkWithoutFragmentEntryGroupView()
		throws Exception {

		Group group1 = GroupTestUtil.addGroup();

		Group group2 = GroupTestUtil.addGroupWithType(
			GroupConstants.TYPE_SITE_PRIVATE);

		FragmentEntry fragmentEntry1 = _addFragmentEntry(group2);

		FragmentEntry fragmentEntry2 = _addFragmentEntry(
			_groupLocalService.getCompanyGroup(group1.getCompanyId()));

		DepotEntry depotEntry = _depotEntryService.addDepotEntry(
			RandomTestUtil.randomLocaleStringMap(), null,
			DepotConstants.TYPE_DESIGN_LIBRARY,
			ServiceContextTestUtil.getServiceContext());

		_depotEntryGroupRelLocalService.addDepotEntryGroupRel(
			depotEntry.getDepotEntryId(), group1.getGroupId());

		FragmentEntry fragmentEntry3 = _addFragmentEntry(depotEntry.getGroup());

		Layout layout = LayoutTestUtil.addTypeContentLayout(group1);

		try (ContextUserReplace contextUserReplace = new ContextUserReplace(
				UserTestUtil.addGroupUser(
					group1, RoleConstants.SITE_ADMINISTRATOR))) {

			PrincipalException.MustHavePermission principalException =
				Assert.assertThrows(
					PrincipalException.MustHavePermission.class,
					() -> _addFragmentEntryLink(fragmentEntry1, layout));

			Assert.assertArrayEquals(
				new String[] {ActionKeys.VIEW}, principalException.actionId);

			FragmentEntryLink fragmentEntryLink = _addFragmentEntryLink(
				fragmentEntry2, layout);

			Assert.assertEquals(
				fragmentEntry2.getExternalReferenceCode(),
				fragmentEntryLink.getFragmentEntryERC());

			fragmentEntryLink = _addFragmentEntryLink(fragmentEntry3, layout);

			Assert.assertEquals(
				fragmentEntry3.getExternalReferenceCode(),
				fragmentEntryLink.getFragmentEntryERC());
		}

		_depotEntryService.deleteDepotEntry(depotEntry.getDepotEntryId());

		_groupLocalService.deleteGroup(group1);
		_groupLocalService.deleteGroup(group2);

		_fragmentCollectionLocalService.deleteFragmentCollection(
			fragmentEntry2.getFragmentCollectionId());
	}

	private void _testDeleteFragmentEntryLink() throws Exception {
		Group group = GroupTestUtil.addGroup();

		FragmentEntry fragmentEntry = _addFragmentEntry(group);
		Layout layout = LayoutTestUtil.addTypeContentLayout(group);

		FragmentEntryLink fragmentEntryLink =
			FragmentTestUtil.addFragmentEntryLink(
				fragmentEntry, layout.getPlid());

		_fragmentEntryLinkService.deleteFragmentEntryLink(
			fragmentEntryLink.getFragmentEntryLinkId());

		Assert.assertNull(
			_fragmentEntryLinkLocalService.fetchFragmentEntryLink(
				fragmentEntryLink.getFragmentEntryLinkId()));
	}

	private void _testDeleteFragmentEntryLinkByExternalReferenceCode()
		throws Exception {

		Group group = GroupTestUtil.addGroup();

		FragmentEntry fragmentEntry = _addFragmentEntry(group);
		Layout layout = LayoutTestUtil.addTypeContentLayout(group);

		FragmentEntryLink fragmentEntryLink =
			_fragmentEntryLinkService.addFragmentEntryLink(
				null, group.getGroupId(),
				fragmentEntry.getExternalReferenceCode(),
				ScopeUtil.getItemScopeExternalReferenceCode(
					fragmentEntry.getGroupId(), group.getGroupId()),
				_segmentsExperienceLocalService.
					fetchDefaultSegmentsExperienceId(layout.getPlid()),
				layout.getPlid(), StringPool.BLANK, null,
				ServiceContextTestUtil.getServiceContext(
					group, TestPropsValues.getUserId()));

		_fragmentEntryLinkService.deleteFragmentEntryLink(
			fragmentEntryLink.getExternalReferenceCode(),
			fragmentEntryLink.getGroupId());

		Assert.assertNull(
			_fragmentEntryLinkLocalService.fetchFragmentEntryLink(
				fragmentEntryLink.getFragmentEntryLinkId()));
	}

	private void _testDeleteFragmentEntryLinkByExternalReferenceCodeWithoutDeletePermission()
		throws Exception {

		Group group = GroupTestUtil.addGroup();

		FragmentEntry fragmentEntry = _addFragmentEntry(group);
		Layout layout = LayoutTestUtil.addTypeContentLayout(group);

		FragmentEntryLink fragmentEntryLink =
			_fragmentEntryLinkService.addFragmentEntryLink(
				null, group.getGroupId(),
				fragmentEntry.getExternalReferenceCode(),
				ScopeUtil.getItemScopeExternalReferenceCode(
					fragmentEntry.getGroupId(), group.getGroupId()),
				_segmentsExperienceLocalService.
					fetchDefaultSegmentsExperienceId(layout.getPlid()),
				layout.getPlid(), StringPool.BLANK, null,
				ServiceContextTestUtil.getServiceContext(
					group, TestPropsValues.getUserId()));

		try (ContextUserReplace contextUserReplace = new ContextUserReplace(
				UserTestUtil.addGroupUser(group, RoleConstants.SITE_MEMBER))) {

			Assert.assertThrows(
				PrincipalException.class,
				() -> _fragmentEntryLinkService.deleteFragmentEntryLink(
					fragmentEntryLink.getExternalReferenceCode(),
					fragmentEntryLink.getGroupId()));
		}
	}

	private void _testGetFragmentEntryLinkByExternalReferenceCode()
		throws Exception {

		Group group = GroupTestUtil.addGroup();

		FragmentEntry fragmentEntry = _addFragmentEntry(group);
		Layout layout = LayoutTestUtil.addTypeContentLayout(group);

		FragmentEntryLink fragmentEntryLink =
			_fragmentEntryLinkService.addFragmentEntryLink(
				null, group.getGroupId(),
				fragmentEntry.getExternalReferenceCode(),
				ScopeUtil.getItemScopeExternalReferenceCode(
					fragmentEntry.getGroupId(), group.getGroupId()),
				_segmentsExperienceLocalService.
					fetchDefaultSegmentsExperienceId(layout.getPlid()),
				layout.getPlid(), StringPool.BLANK, null,
				ServiceContextTestUtil.getServiceContext(
					group, TestPropsValues.getUserId()));

		FragmentEntryLink curFragmentEntryLink =
			_fragmentEntryLinkService.
				getFragmentEntryLinkByExternalReferenceCode(
					fragmentEntryLink.getExternalReferenceCode(),
					fragmentEntryLink.getGroupId());

		Assert.assertEquals(
			fragmentEntryLink.getFragmentEntryLinkId(),
			curFragmentEntryLink.getFragmentEntryLinkId());
	}

	private void _testGetFragmentEntryLinkByExternalReferenceCodeWithoutLayoutViewPermission()
		throws Exception {

		Group group = GroupTestUtil.addGroup();

		FragmentEntry fragmentEntry = _addFragmentEntry(group);
		Layout layout = LayoutTestUtil.addTypeContentLayout(group, true, false);

		FragmentEntryLink fragmentEntryLink =
			FragmentTestUtil.addFragmentEntryLink(
				fragmentEntry, group, layout.getPlid());

		try (ContextUserReplace contextUserReplace = new ContextUserReplace(
				UserTestUtil.addUser())) {

			Assert.assertThrows(
				PrincipalException.MustHavePermission.class,
				() ->
					_fragmentEntryLinkService.
						getFragmentEntryLinkByExternalReferenceCode(
							fragmentEntryLink.getExternalReferenceCode(),
							fragmentEntryLink.getGroupId()));
		}
	}

	private void _testGetFragmentEntryLinkByExternalReferenceCodeWithoutViewPermission()
		throws Exception {

		Group group = GroupTestUtil.addGroup();

		FragmentEntry fragmentEntry = _addFragmentEntry(group);
		Layout layout = LayoutTestUtil.addTypeContentLayout(group);

		ServiceContext serviceContext =
			ServiceContextTestUtil.getServiceContext(
				group, TestPropsValues.getUserId());

		FragmentEntryLink fragmentEntryLink =
			_fragmentEntryLinkService.addFragmentEntryLink(
				null, group.getGroupId(),
				fragmentEntry.getExternalReferenceCode(),
				ScopeUtil.getItemScopeExternalReferenceCode(
					fragmentEntry.getGroupId(), group.getGroupId()),
				_segmentsExperienceLocalService.
					fetchDefaultSegmentsExperienceId(layout.getPlid()),
				layout.getPlid(), StringPool.BLANK, null, serviceContext);

		RoleTestUtil.removeResourcePermission(
			RoleConstants.GUEST, FragmentEntryLink.class.getName(),
			ResourceConstants.SCOPE_INDIVIDUAL,
			String.valueOf(fragmentEntryLink.getFragmentEntryLinkId()),
			ActionKeys.VIEW);
		RoleTestUtil.removeResourcePermission(
			RoleConstants.SITE_MEMBER, FragmentEntryLink.class.getName(),
			ResourceConstants.SCOPE_INDIVIDUAL,
			String.valueOf(fragmentEntryLink.getFragmentEntryLinkId()),
			ActionKeys.VIEW);

		try (ContextUserReplace contextUserReplace = new ContextUserReplace(
				UserTestUtil.addGroupUser(group, RoleConstants.SITE_MEMBER))) {

			Assert.assertNotNull(
				_fragmentEntryLinkService.
					getFragmentEntryLinkByExternalReferenceCode(
						fragmentEntryLink.getExternalReferenceCode(),
						fragmentEntryLink.getGroupId()));
		}
	}

	@Inject
	private DepotEntryGroupRelLocalService _depotEntryGroupRelLocalService;

	@Inject
	private DepotEntryService _depotEntryService;

	@Inject
	private FragmentCollectionLocalService _fragmentCollectionLocalService;

	@Inject
	private FragmentEntryLinkLocalService _fragmentEntryLinkLocalService;

	@Inject
	private FragmentEntryLinkService _fragmentEntryLinkService;

	@Inject
	private GroupLocalService _groupLocalService;

	@Inject
	private SegmentsExperienceLocalService _segmentsExperienceLocalService;

}