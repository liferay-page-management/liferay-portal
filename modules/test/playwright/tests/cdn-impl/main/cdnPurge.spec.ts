/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

import {expect, mergeTests, request} from '@playwright/test';
import {Server, createServer} from 'http';
import {AddressInfo} from 'net';

import {dataApiHelpersTest} from '../../../fixtures/dataApiHelpersTest';
import {featureFlagsTest} from '../../../fixtures/featureFlagsTest';
import {isolatedSiteTest} from '../../../fixtures/isolatedSiteTest';
import {loginTest} from '../../../fixtures/loginTest';
import {liferayConfig} from '../../../liferay.config';
import getRandomString from '../../../utils/getRandomString';

const CDN_CONFIGURATION_URL =
	'/o/headless-admin-configuration/v1.0/instance-configurations/com.liferay.cdn.configuration.CDNConfiguration';

const test = mergeTests(
	dataApiHelpersTest,
	featureFlagsTest({
		'LPD-65399': {enabled: true},
		'LPD-107638': {enabled: true},
		'LPS-155284': {enabled: true},
	}),
	isolatedSiteTest,
	loginTest()
);

async function startFakeCDN(): Promise<{
	bodies: {tags: string[]}[];
	server: Server;
	url: string;
}> {
	const bodies = [];

	const server = createServer((incomingMessage, serverResponse) => {
		let body = '';

		incomingMessage.on('data', (chunk) => {
			body += chunk;
		});

		incomingMessage.on('end', () => {
			bodies.push(JSON.parse(body));

			serverResponse.writeHead(200);
			serverResponse.end();
		});
	});

	await new Promise<void>((resolve) =>
		server.listen(0, '127.0.0.1', resolve)
	);

	const {port} = server.address() as AddressInfo;

	return {bodies, server, url: `http://127.0.0.1:${port}/purge`};
}

test(
	'Adding and deleting a page purges the cache tags its guest response carries',
	{tag: '@LPD-115753'},
	async ({apiHelpers, site}) => {
		const fakeCDN = await startFakeCDN();

		const originalConfiguration = await apiHelpers.get(
			`${liferayConfig.environment.baseUrl}${CDN_CONFIGURATION_URL}`
		);

		try {
			await apiHelpers.put(
				`${liferayConfig.environment.baseUrl}${CDN_CONFIGURATION_URL}`,
				{
					data: {
						externalReferenceCode:
							'com.liferay.cdn.configuration.CDNConfiguration',
						properties: {
							coalesceWindowMs: 100,
							emitCacheTags: true,
							enabled: true,
							endpoint: fakeCDN.url,
							templateKey: 'custom',
						},
					},
					failOnStatusCode: true,
				}
			);

			const layout = await apiHelpers.jsonWebServicesLayout.addLayout({
				groupId: String(site.id),
				title: getRandomString(),
			});

			const layoutCacheTag = `lfr-p${layout.plid}`;
			const siteCacheTag = `lfr-s${site.id}`;

			await expect
				.poll(() => fakeCDN.bodies.flatMap((body) => body.tags), {
					timeout: 30000,
				})
				.toContain(siteCacheTag);

			const guestRequestContext = await request.newContext({
				baseURL: liferayConfig.environment.baseUrl,
			});

			try {
				const response = await guestRequestContext.get(
					`/web${site.friendlyUrlPath}${layout.friendlyURL}`
				);

				expect(response.ok()).toBeTruthy();
				expect(response.headers()['cache-tag'].split(',')).toEqual(
					expect.arrayContaining([layoutCacheTag, siteCacheTag])
				);
			}
			finally {
				await guestRequestContext.dispose();
			}

			fakeCDN.bodies.length = 0;

			await apiHelpers.jsonWebServicesLayout.deleteLayout(layout.plid);

			await expect
				.poll(() => fakeCDN.bodies.flatMap((body) => body.tags), {
					timeout: 30000,
				})
				.toEqual(
					expect.arrayContaining([layoutCacheTag, siteCacheTag])
				);
		}
		finally {
			await apiHelpers.put(
				`${liferayConfig.environment.baseUrl}${CDN_CONFIGURATION_URL}`,
				{
					data: {
						externalReferenceCode:
							'com.liferay.cdn.configuration.CDNConfiguration',
						properties: originalConfiguration?.properties ?? {
							enabled: false,
						},
					},
				}
			);

			await new Promise((resolve) => fakeCDN.server.close(resolve));
		}
	}
);
