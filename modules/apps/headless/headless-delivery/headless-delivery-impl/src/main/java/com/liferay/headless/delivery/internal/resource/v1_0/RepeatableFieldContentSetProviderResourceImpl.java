/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.headless.delivery.internal.resource.v1_0;

import com.liferay.headless.delivery.dto.v1_0.RepeatableFieldContentSetProvider;
import com.liferay.headless.delivery.internal.resource.v1_0.util.ContentSetProviderUtil;
import com.liferay.headless.delivery.resource.v1_0.RepeatableFieldContentSetProviderResource;
import com.liferay.info.collection.provider.RepeatableFieldInfoItemCollectionProvider;
import com.liferay.info.exception.NoSuchFormVariationException;
import com.liferay.info.field.InfoField;
import com.liferay.info.field.InfoFieldSetEntry;
import com.liferay.info.form.InfoForm;
import com.liferay.info.item.InfoItemFormVariation;
import com.liferay.info.item.InfoItemServiceRegistry;
import com.liferay.info.item.provider.InfoItemFormVariationsProvider;
import com.liferay.info.item.provider.RepeatableFieldsInfoItemFormProvider;
import com.liferay.portal.kernel.log.Log;
import com.liferay.portal.kernel.log.LogFactoryUtil;
import com.liferay.portal.kernel.security.permission.ActionKeys;
import com.liferay.portal.kernel.security.permission.PermissionThreadLocal;
import com.liferay.portal.kernel.service.permission.GroupPermissionUtil;
import com.liferay.portal.kernel.util.ListUtil;
import com.liferay.portal.kernel.util.Validator;
import com.liferay.portal.vulcan.pagination.Page;
import com.liferay.portal.vulcan.pagination.Pagination;

import jakarta.ws.rs.BadRequestException;

import java.util.Collections;
import java.util.List;
import java.util.Objects;

import org.osgi.service.component.annotations.Component;
import org.osgi.service.component.annotations.Reference;
import org.osgi.service.component.annotations.ServiceScope;

/**
 * @author Thiago Buarque
 */
@Component(
	properties = "OSGI-INF/liferay/rest/v1_0/repeatable-field-content-set-provider.properties",
	scope = ServiceScope.PROTOTYPE,
	service = RepeatableFieldContentSetProviderResource.class
)
public class RepeatableFieldContentSetProviderResourceImpl
	extends BaseRepeatableFieldContentSetProviderResourceImpl {

	@Override
	public Page<RepeatableFieldContentSetProvider>
			getSiteRepeatableFieldContentSetProvidersPage(
				Long siteId, String itemSubtype, String itemType, String search,
				Pagination pagination)
		throws Exception {

		if (itemType == null) {
			throw new BadRequestException("Item type is null");
		}

		GroupPermissionUtil.check(
			PermissionThreadLocal.getPermissionChecker(), siteId,
			ActionKeys.VIEW);

		return ContentSetProviderUtil.getContentSetProvidersPage(
			transform(
				_getRepeatableInfoFieldSetEntries(
					siteId, itemSubtype, itemType),
				infoFieldSetEntry -> _toRepeatableFieldContentSetProvider(
					itemSubtype, infoFieldSetEntry, itemType)),
			pagination, search, RepeatableFieldContentSetProvider::getTitle);
	}

	private List<InfoFieldSetEntry> _getRepeatableInfoFieldSetEntries(
			long groupId, String itemSubtype, String itemType)
		throws Exception {

		if (Validator.isNotNull(itemSubtype) &&
			!_hasInfoItemFormVariation(groupId, itemSubtype, itemType)) {

			return Collections.emptyList();
		}

		RepeatableFieldsInfoItemFormProvider<?>
			repeatableFieldsInfoItemFormProvider =
				_infoItemServiceRegistry.getFirstInfoItemService(
					RepeatableFieldsInfoItemFormProvider.class, itemType);

		if (repeatableFieldsInfoItemFormProvider == null) {
			return Collections.emptyList();
		}

		InfoForm infoForm = null;

		try {
			infoForm =
				repeatableFieldsInfoItemFormProvider.
					getRepeatableFieldsInfoForm(itemSubtype);
		}
		catch (NoSuchFormVariationException noSuchFormVariationException) {
			if (_log.isDebugEnabled()) {
				_log.debug(noSuchFormVariationException);
			}

			return Collections.emptyList();
		}

		return ListUtil.filter(
			infoForm.getInfoFieldSetEntries(),
			infoFieldSetEntry -> {
				if (infoFieldSetEntry instanceof InfoField<?> infoField) {
					return infoField.isRepeatable();
				}

				return true;
			});
	}

	private boolean _hasInfoItemFormVariation(
		long groupId, String itemSubtype, String itemType) {

		InfoItemFormVariationsProvider<?> infoItemFormVariationsProvider =
			_infoItemServiceRegistry.getFirstInfoItemService(
				InfoItemFormVariationsProvider.class, itemType);

		if (infoItemFormVariationsProvider == null) {
			return false;
		}

		for (InfoItemFormVariation infoItemFormVariation :
				infoItemFormVariationsProvider.getInfoItemFormVariations(
					groupId)) {

			if (Objects.equals(infoItemFormVariation.getKey(), itemSubtype)) {
				return true;
			}
		}

		return false;
	}

	private RepeatableFieldContentSetProvider
		_toRepeatableFieldContentSetProvider(
			String formVariationKey, InfoFieldSetEntry infoFieldSetEntry,
			String itemClassName) {

		return new RepeatableFieldContentSetProvider() {
			{
				setFieldName(infoFieldSetEntry::getUniqueId);
				setItemSubtype(() -> formVariationKey);
				setItemType(() -> itemClassName);
				setKey(
					RepeatableFieldInfoItemCollectionProvider.class::getName);
				setTitle(
					() -> infoFieldSetEntry.getLabel(
						contextAcceptLanguage.getPreferredLocale()));
			}
		};
	}

	private static final Log _log = LogFactoryUtil.getLog(
		RepeatableFieldContentSetProviderResourceImpl.class);

	@Reference
	private InfoItemServiceRegistry _infoItemServiceRegistry;

}