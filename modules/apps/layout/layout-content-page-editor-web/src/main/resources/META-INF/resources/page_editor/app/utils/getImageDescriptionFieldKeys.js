/**
 * SPDX-FileCopyrightText: (c) 2000 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

export default function getImageDescriptionFieldKeys(fields) {
	return fields.flatMap((field) =>
		'fields' in field
			? field.fields.map((fieldSetField) => fieldSetField.key)
			: [field.key]
	);
}
