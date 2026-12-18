/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.layout.seo.service.impl;

import com.liferay.layout.seo.exception.LayoutSEOStructuredDataDataException;
import com.liferay.layout.seo.model.LayoutSEOStructuredData;
import com.liferay.layout.seo.service.base.LayoutSEOStructuredDataLocalServiceBaseImpl;
import com.liferay.layout.seo.structured.data.LayoutSEOStructuredDataProperty;
import com.liferay.layout.seo.structured.data.LayoutSEOStructuredDataType;
import com.liferay.layout.seo.structured.data.LayoutSEOStructuredDataTypeRegistry;
import com.liferay.petra.string.StringBundler;
import com.liferay.portal.aop.AopService;
import com.liferay.portal.kernel.exception.PortalException;
import com.liferay.portal.kernel.json.JSONArray;
import com.liferay.portal.kernel.json.JSONException;
import com.liferay.portal.kernel.json.JSONFactory;
import com.liferay.portal.kernel.json.JSONObject;
import com.liferay.portal.kernel.model.User;
import com.liferay.portal.kernel.service.ServiceContext;
import com.liferay.portal.kernel.service.UserLocalService;
import com.liferay.portal.kernel.util.Validator;

import java.util.Date;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;

import org.osgi.service.component.annotations.Component;
import org.osgi.service.component.annotations.Reference;

/**
 * @author Brian Wing Shun Chan
 */
@Component(
	property = "model.class.name=com.liferay.layout.seo.model.LayoutSEOStructuredData",
	service = AopService.class
)
public class LayoutSEOStructuredDataLocalServiceImpl
	extends LayoutSEOStructuredDataLocalServiceBaseImpl {

	@Override
	public LayoutSEOStructuredData addOrUpdateLayoutSEOStructuredData(
			long userId, long groupId, long classNameId, long classPK,
			String data, boolean enabled, ServiceContext serviceContext)
		throws PortalException {

		_validate(data);

		User user = _userLocalService.getUser(userId);

		LayoutSEOStructuredData layoutSEOStructuredData =
			layoutSEOStructuredDataPersistence.fetchByC_C_C(
				user.getCompanyId(), classNameId, classPK);

		if (layoutSEOStructuredData == null) {
			layoutSEOStructuredData = layoutSEOStructuredDataPersistence.create(
				counterLocalService.increment());

			layoutSEOStructuredData.setGroupId(groupId);
			layoutSEOStructuredData.setCompanyId(user.getCompanyId());
			layoutSEOStructuredData.setUserId(user.getUserId());
			layoutSEOStructuredData.setUserName(user.getFullName());
			layoutSEOStructuredData.setCreateDate(
				serviceContext.getCreateDate(new Date()));
			layoutSEOStructuredData.setClassNameId(classNameId);
			layoutSEOStructuredData.setClassPK(classPK);
		}

		layoutSEOStructuredData.setModifiedDate(
			serviceContext.getModifiedDate(new Date()));
		layoutSEOStructuredData.setData(data);
		layoutSEOStructuredData.setEnabled(enabled);

		return layoutSEOStructuredDataPersistence.update(
			layoutSEOStructuredData);
	}

	@Override
	public LayoutSEOStructuredData deleteLayoutSEOStructuredData(
		long companyId, long classNameId, long classPK) {

		LayoutSEOStructuredData layoutSEOStructuredData =
			layoutSEOStructuredDataPersistence.fetchByC_C_C(
				companyId, classNameId, classPK);

		if (layoutSEOStructuredData == null) {
			return null;
		}

		return layoutSEOStructuredDataPersistence.remove(
			layoutSEOStructuredData);
	}

	@Override
	public LayoutSEOStructuredData fetchLayoutSEOStructuredData(
		long companyId, long classNameId, long classPK) {

		return layoutSEOStructuredDataPersistence.fetchByC_C_C(
			companyId, classNameId, classPK);
	}

	private void _validate(String data) throws PortalException {
		if (Validator.isNull(data)) {
			throw new LayoutSEOStructuredDataDataException("Data is null");
		}

		JSONObject jsonObject = null;

		try {
			jsonObject = _jsonFactory.createJSONObject(data);
		}
		catch (JSONException jsonException) {
			throw new LayoutSEOStructuredDataDataException(jsonException);
		}

		LayoutSEOStructuredDataType layoutSEOStructuredDataType =
			_layoutSEOStructuredDataTypeRegistry.getLayoutSEOStructuredDataType(
				jsonObject.getString("type"));

		if (layoutSEOStructuredDataType == null) {
			throw new LayoutSEOStructuredDataDataException(
				"Invalid Schema.org type " + jsonObject.getString("type"));
		}

		_validateProperties(
			jsonObject.getJSONArray("structuredDataProperties"),
			layoutSEOStructuredDataType.getLayoutSEOStructuredDataProperties());
	}

	private void _validateProperties(
			JSONArray jsonArray,
			List<LayoutSEOStructuredDataProperty>
				layoutSEOStructuredDataProperties)
		throws PortalException {

		if (jsonArray == null) {
			return;
		}

		Set<String> names = new HashSet<>();

		for (int i = 0; i < jsonArray.length(); i++) {
			JSONObject jsonObject = jsonArray.getJSONObject(i);

			String name = jsonObject.getString("name");

			if (!names.add(name)) {
				throw new LayoutSEOStructuredDataDataException(
					"Duplicate property " + name);
			}

			LayoutSEOStructuredDataProperty layoutSEOStructuredDataProperty =
				null;

			for (LayoutSEOStructuredDataProperty
					curLayoutSEOStructuredDataProperty :
						layoutSEOStructuredDataProperties) {

				if (Objects.equals(
						name, curLayoutSEOStructuredDataProperty.getName())) {

					layoutSEOStructuredDataProperty =
						curLayoutSEOStructuredDataProperty;

					break;
				}
			}

			if (layoutSEOStructuredDataProperty == null) {
				throw new LayoutSEOStructuredDataDataException(
					"Invalid property " + name);
			}

			if (layoutSEOStructuredDataProperty.isSystem()) {
				throw new LayoutSEOStructuredDataDataException(
					"Invalid system property " + name);
			}

			if (jsonObject.has("structuredDataProperties")) {
				if (jsonObject.has("fieldKey") || jsonObject.has("value")) {
					throw new LayoutSEOStructuredDataDataException(
						"Property " + name +
							" must not have a field key or a value");
				}

				if (!jsonObject.has("type")) {
					throw new LayoutSEOStructuredDataDataException(
						"Property " + name + " must have a type");
				}

				if (!Objects.equals(
						jsonObject.getString("type"),
						layoutSEOStructuredDataProperty.getType())) {

					throw new LayoutSEOStructuredDataDataException(
						StringBundler.concat(
							"Invalid type ", jsonObject.getString("type"),
							" for property ", name));
				}

				_validateProperties(
					jsonObject.getJSONArray("structuredDataProperties"),
					layoutSEOStructuredDataProperty.
						getLayoutSEOStructuredDataProperties());
			}
			else if (jsonObject.has("type")) {
				throw new LayoutSEOStructuredDataDataException(
					"Property " + name + " must not have a type");
			}
			else if (jsonObject.has("fieldKey") == jsonObject.has("value")) {
				throw new LayoutSEOStructuredDataDataException(
					"Property " + name +
						" must have either a field key or a value");
			}
		}
	}

	@Reference
	private JSONFactory _jsonFactory;

	@Reference
	private LayoutSEOStructuredDataTypeRegistry
		_layoutSEOStructuredDataTypeRegistry;

	@Reference
	private UserLocalService _userLocalService;

}