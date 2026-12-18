import assert from 'node:assert/strict';
import { Client } from '@modelcontextprotocol/sdk/client/index.js';
import { StdioClientTransport } from '@modelcontextprotocol/sdk/client/stdio.js';
const client = new Client({name:'test',version:'1'});
await client.connect(new StdioClientTransport({command:process.execPath,args:['server.mjs']}));
try {
  assert.deepEqual((await client.listTools()).tools.map(t=>t.name), ['check_evidence','prepare_draft']);
  assert.match((await client.getPrompt({name:'apply'})).messages[0].content.text,/Never send/);
  const post = 'Northwind needs a SQL analyst familiar with dbt. Send a resume to jobs@northwind.test.';
  const call = (name,args) => client.callTool({name,arguments:{post,...args}});
  const check = await call('check_evidence',{resume:'SQL reporting',requirements:['SQL','dbt']});
  assert.deepEqual(JSON.parse(check.content[0].text).evidence.map(e=>e.inResume),[true,false]);
  const draft = {to:'jobs@northwind.test',cc:[],role:'Analyst',company:'Northwind',fit:'SQL',
    subject:'Analyst application',body:'Hello,\nI build SQL reports.'};
  assert.deepEqual(JSON.parse((await call('prepare_draft',draft)).content[0].text),draft);
  for (const change of [{cc:[draft.to]},{subject:'Role\nBcc: x'},{to:'else@northwind.test'},{body:'\u202ehidden'}])
    assert.equal((await call('prepare_draft',{...draft,...change})).isError,true);
} finally { await client.close(); }
