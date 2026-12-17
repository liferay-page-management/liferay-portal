/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.layout.page.template.internal.upgrade.v6_2_3;

import com.liferay.layout.util.constants.LayoutDataItemTypeConstants;
import com.liferay.petra.function.transform.TransformUtil;
import com.liferay.petra.string.StringBundler;
import com.liferay.portal.kernel.dao.jdbc.AutoBatchPreparedStatementUtil;
import com.liferay.portal.kernel.json.JSONArray;
import com.liferay.portal.kernel.json.JSONFactoryUtil;
import com.liferay.portal.kernel.json.JSONObject;
import com.liferay.portal.kernel.upgrade.UpgradeProcess;
import com.liferay.portal.kernel.util.StringUtil;
import com.liferay.portal.kernel.util.Validator;

import java.sql.PreparedStatement;
import java.sql.ResultSet;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * @author Ben Demetrius
 */
public class LayoutPageTemplateStructureRelUpgradeProcess
	extends UpgradeProcess {

	@Override
	protected void doUpgrade() throws Exception {
		try (PreparedStatement selectFragmentEntryLinkPreparedStatement =
				connection.prepareStatement(
					StringBundler.concat(
						"select html, namespace from FragmentEntryLink where ",
						"fragmentEntryLinkId = ? and ctCollectionId in (0, ?) ",
						"order by ctCollectionId desc"));
			PreparedStatement selectPreparedStatement =
				connection.prepareStatement(
					StringBundler.concat(
						"select ctCollectionId, data_, ",
						"lPageTemplateStructureRelId from ",
						"LayoutPageTemplateStructureRel where data_ like ",
						"'%\"",
						LayoutDataItemTypeConstants.TYPE_FRAGMENT_DROP_ZONE,
						"\"%'"));
			PreparedStatement updatePreparedStatement =
				AutoBatchPreparedStatementUtil.autoBatch(
					connection,
					"update LayoutPageTemplateStructureRel set data_ = ? " +
						"where ctCollectionId = ? and " +
							"lPageTemplateStructureRelId = ?");

			ResultSet resultSet = selectPreparedStatement.executeQuery()) {

			while (resultSet.next()) {
				String dataJSON = resultSet.getString("data_");

				if (Validator.isNull(dataJSON)) {
					continue;
				}

				JSONObject dataJSONObject = JSONFactoryUtil.createJSONObject(
					dataJSON);

				JSONObject itemsJSONObject = dataJSONObject.getJSONObject(
					"items");

				if (itemsJSONObject == null) {
					continue;
				}

				long ctCollectionId = resultSet.getLong("ctCollectionId");

				if (!_updateFragmentDropZoneIds(
						ctCollectionId, itemsJSONObject,
						selectFragmentEntryLinkPreparedStatement)) {

					continue;
				}

				updatePreparedStatement.setString(1, dataJSONObject.toString());
				updatePreparedStatement.setLong(2, ctCollectionId);
				updatePreparedStatement.setLong(
					3, resultSet.getLong("lPageTemplateStructureRelId"));
				updatePreparedStatement.addBatch();
			}

			updatePreparedStatement.executeBatch();
		}
	}

	private List<JSONObject> _getFragmentDropZoneItemConfigJSONObjects(
		String itemId, JSONObject itemJSONObject, JSONObject itemsJSONObject) {

		List<String> fragmentDropZoneItemIds = new ArrayList<>();

		JSONArray childrenJSONArray = itemJSONObject.getJSONArray("children");

		if (childrenJSONArray != null) {
			for (int i = 0; i < childrenJSONArray.length(); i++) {
				fragmentDropZoneItemIds.add(childrenJSONArray.getString(i));
			}
		}

		for (String curItemId : itemsJSONObject.keySet()) {
			JSONObject curItemJSONObject = itemsJSONObject.getJSONObject(
				curItemId);

			if (!itemId.equals(curItemJSONObject.getString("parentId")) ||
				fragmentDropZoneItemIds.contains(curItemId)) {

				continue;
			}

			fragmentDropZoneItemIds.add(curItemId);
		}

		return TransformUtil.transform(
			fragmentDropZoneItemIds,
			fragmentDropZoneItemId -> {
				JSONObject fragmentDropZoneItemJSONObject =
					itemsJSONObject.getJSONObject(fragmentDropZoneItemId);

				if ((fragmentDropZoneItemJSONObject == null) ||
					!Objects.equals(
						LayoutDataItemTypeConstants.TYPE_FRAGMENT_DROP_ZONE,
						fragmentDropZoneItemJSONObject.getString("type"))) {

					return null;
				}

				JSONObject itemConfigJSONObject =
					fragmentDropZoneItemJSONObject.getJSONObject("config");

				if ((itemConfigJSONObject == null) ||
					Validator.isNull(
						itemConfigJSONObject.getString("fragmentDropZoneId"))) {

					return null;
				}

				return itemConfigJSONObject;
			});
	}

	private Pattern _getPattern(String fragmentDropZoneIdTemplate) {
		StringBundler sb = new StringBundler();

		for (String part :
				fragmentDropZoneIdTemplate.split(
					Pattern.quote(_NAMESPACE_PLACEHOLDER), -1)) {

			if (sb.index() > 0) {
				sb.append("[a-z]{4}");
			}

			sb.append(Pattern.quote(part));
		}

		return Pattern.compile(sb.toString());
	}

	private boolean _updateFragmentDropZoneIds(
		List<JSONObject> fragmentDropZoneItemConfigJSONObjects, String html,
		String namespace) {

		if (Validator.isNull(html)) {
			return false;
		}

		Map<Pattern, String> fragmentDropZoneIdPatterns = new LinkedHashMap<>();
		Set<String> fragmentDropZoneIds = new HashSet<>();

		Matcher matcher = _fragmentDropZoneIdPattern.matcher(html);

		while (matcher.find()) {
			String fragmentDropZoneIdTemplate = matcher.group(2);

			String fragmentDropZoneId = StringUtil.replace(
				fragmentDropZoneIdTemplate, _NAMESPACE_PLACEHOLDER, namespace);

			fragmentDropZoneIds.add(fragmentDropZoneId);

			if (!fragmentDropZoneIdTemplate.contains(_NAMESPACE_PLACEHOLDER)) {
				continue;
			}

			fragmentDropZoneIdPatterns.put(
				_getPattern(fragmentDropZoneIdTemplate), fragmentDropZoneId);
		}

		if (fragmentDropZoneIdPatterns.isEmpty()) {
			return false;
		}

		Set<String> usedFragmentDropZoneIds = new HashSet<>();

		for (JSONObject itemConfigJSONObject :
				fragmentDropZoneItemConfigJSONObjects) {

			String fragmentDropZoneId = itemConfigJSONObject.getString(
				"fragmentDropZoneId");

			if (!fragmentDropZoneIds.contains(fragmentDropZoneId)) {
				continue;
			}

			usedFragmentDropZoneIds.add(fragmentDropZoneId);
		}

		boolean updated = false;

		for (JSONObject itemConfigJSONObject :
				fragmentDropZoneItemConfigJSONObjects) {

			String fragmentDropZoneId = itemConfigJSONObject.getString(
				"fragmentDropZoneId");

			if (fragmentDropZoneIds.contains(fragmentDropZoneId)) {
				continue;
			}

			for (Map.Entry<Pattern, String> entry :
					fragmentDropZoneIdPatterns.entrySet()) {

				Pattern pattern = entry.getKey();

				Matcher fragmentDropZoneIdMatcher = pattern.matcher(
					fragmentDropZoneId);

				if (!fragmentDropZoneIdMatcher.matches() ||
					usedFragmentDropZoneIds.contains(entry.getValue())) {

					continue;
				}

				itemConfigJSONObject.put(
					"fragmentDropZoneId", entry.getValue());

				usedFragmentDropZoneIds.add(entry.getValue());

				updated = true;

				break;
			}
		}

		return updated;
	}

	private boolean _updateFragmentDropZoneIds(
			long ctCollectionId, JSONObject itemsJSONObject,
			PreparedStatement selectFragmentEntryLinkPreparedStatement)
		throws Exception {

		boolean updated = false;

		for (String itemId : itemsJSONObject.keySet()) {
			JSONObject itemJSONObject = itemsJSONObject.getJSONObject(itemId);

			if (!Objects.equals(
					LayoutDataItemTypeConstants.TYPE_FRAGMENT,
					itemJSONObject.getString("type"))) {

				continue;
			}

			JSONObject itemConfigJSONObject = itemJSONObject.getJSONObject(
				"config");

			if (itemConfigJSONObject == null) {
				continue;
			}

			List<JSONObject> fragmentDropZoneItemConfigJSONObjects =
				_getFragmentDropZoneItemConfigJSONObjects(
					itemId, itemJSONObject, itemsJSONObject);

			if (fragmentDropZoneItemConfigJSONObjects.isEmpty()) {
				continue;
			}

			selectFragmentEntryLinkPreparedStatement.setLong(
				1, itemConfigJSONObject.getLong("fragmentEntryLinkId"));
			selectFragmentEntryLinkPreparedStatement.setLong(2, ctCollectionId);

			try (ResultSet resultSet =
					selectFragmentEntryLinkPreparedStatement.executeQuery()) {

				if (resultSet.next() &&
					_updateFragmentDropZoneIds(
						fragmentDropZoneItemConfigJSONObjects,
						resultSet.getString("html"),
						resultSet.getString("namespace"))) {

					updated = true;
				}
			}
		}

		return updated;
	}

	private static final String _NAMESPACE_PLACEHOLDER =
		"${fragmentEntryLinkNamespace}";

	private static final Pattern _fragmentDropZoneIdPattern = Pattern.compile(
		"data-lfr-drop-zone-id=([\"'])(.*?)\\1");

}