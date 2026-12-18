/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */


/**
 * @author Javier Gamarra
 * @generated
 */

	/**
	* A Schema.org property of the structured data.
	*/
	export class StructuredDataProperty {
			"fieldKey"?: string;
			"name"?: string;
			"structuredDataProperties"?: Array<StructuredDataProperty>;
			"type"?: string;
			"value"?: string;

		static "discriminator": string | undefined = undefined;

	static "attributeTypeMap": Array<{
		baseName: string;
		name: string;
		type: string;
	}> = [
		{
			baseName: "fieldKey",
			name: "fieldKey",
			type: "string",
		},
		{
			baseName: "name",
			name: "name",
			type: "string",
		},
		{
			baseName: "structuredDataProperties",
			name: "structuredDataProperties",
			type: "Array<StructuredDataProperty>",
		},
		{
			baseName: "type",
			name: "type",
			type: "string",
		},
		{
			baseName: "value",
			name: "value",
			type: "string",
		},
		];

		static getAttributeTypeMap() {
				return StructuredDataProperty.attributeTypeMap;
		}
	}
