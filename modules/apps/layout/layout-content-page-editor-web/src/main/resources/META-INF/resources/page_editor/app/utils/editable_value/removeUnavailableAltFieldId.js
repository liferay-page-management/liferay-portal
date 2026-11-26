/**
 * SPDX-FileCopyrightText: (c) 2000 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

import InfoItemService from '../../services/InfoItemService';
import getImageDescriptionFieldKeys from '../getImageDescriptionFieldKeys';

export default async function removeUnavailableAltFieldId(editableValue) {
	const altFieldId = editableValue.config?.altFieldId;

	if (!altFieldId) {
		return editableValue;
	}

	const fileEntryIds = new Set(
		Object.values(editableValue)
			.filter((value) => value?.fileEntryId)
			.map((value) => String(value.fileEntryId))
	);

	let fieldsList;

	try {
		fieldsList = await Promise.all(
			Array.from(fileEntryIds).map((fileEntryId) =>
				InfoItemService.getImageDescriptionFields({fileEntryId})
			)
		);
	}
	catch (error) {
		return editableValue;
	}

	if (
		fieldsList.some(
			(fields) =>
				!Array.isArray(fields) ||
				getImageDescriptionFieldKeys(fields).includes(altFieldId)
		)
	) {
		return editableValue;
	}

	const nextConfig = {...editableValue.config};

	delete nextConfig.altFieldId;

	return {...editableValue, config: nextConfig};
}
